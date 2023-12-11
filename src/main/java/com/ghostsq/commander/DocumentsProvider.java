package com.ghostsq.commander;

import android.annotation.TargetApi;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Message;
import android.os.ParcelFileDescriptor;
import android.os.storage.StorageManager;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Root;
import android.util.Log;
import android.util.SparseBooleanArray;
import android.widget.ListAdapter;
import android.widget.Toast;

import com.ghostsq.commander.adapters.CA;
import com.ghostsq.commander.adapters.CommanderAdapter;
import com.ghostsq.commander.adapters.CommanderAdapter.Item;
import com.ghostsq.commander.adapters.Engine;
import com.ghostsq.commander.favorites.Favorite;
import com.ghostsq.commander.favorites.Favorites;
import com.ghostsq.commander.utils.Credentials;
import com.ghostsq.commander.utils.LooperThread;
import com.ghostsq.commander.utils.Utils;

import java.io.FileNotFoundException;
import java.util.Calendar;

import static android.provider.DocumentsContract.Document;

// some guidance:
// https://medium.com/androiddevelopers/building-a-documentsprovider-f7f2fb38e86a
// https://developer.android.com/guide/topics/providers/create-document-provider

@TargetApi(Build.VERSION_CODES.O)
public class DocumentsProvider extends android.provider.DocumentsProvider {
    private final static String TAG = "DocumentsProvider";
    private final static String DOCUMENTS_AUTHORITY = BuildConfig.APPLICATION_ID + ".documents";
    public  ContentResolver cr;
    private Favorites favorites;
    private RootCommander rootCom; // TODO: have a collection
    private StorageManager sm;

    @Override
    public boolean onCreate() {
        Context ctx = super.getContext();
        if( ctx == null ) return false;
        cr = ctx.getContentResolver();
        if( cr == null ) return false;
        if( BuildConfig.DEBUG )
            cr.notifyChange( DocumentsContract.buildRootsUri( DOCUMENTS_AUTHORITY ), null );
        favorites = new Favorites( getContext() );
        favorites.restore();
        return favorites.size() > 0;
    }

    private final static String[] DEFAULT_ROOT_PROJECTION =
      new String[]{
        Root.COLUMN_ROOT_ID,
        Root.COLUMN_ICON,
        Root.COLUMN_TITLE,
        Root.COLUMN_SUMMARY,
        Root.COLUMN_FLAGS,
        Root.COLUMN_DOCUMENT_ID
    };

    @Override
    public Cursor queryRoots( String[] projection ) throws FileNotFoundException {
        final MatrixCursor c = new MatrixCursor( projection != null ? projection : DEFAULT_ROOT_PROJECTION );
        for( Favorite f : favorites ) {
            DocID did = new DocID();
            did.setFID( f.getID() );
            String s_uri = f.getUriString( true ), comment = f.getComment();
            final MatrixCursor.RowBuilder row = c.newRow();
            row.add( Root.COLUMN_ROOT_ID, f.getID() );
            row.add( Root.COLUMN_TITLE,  comment == null ? s_uri : comment  );
            row.add( Root.COLUMN_SUMMARY,comment == null ?  null : s_uri  );
            row.add( Root.COLUMN_FLAGS, Root.FLAG_SUPPORTS_IS_CHILD );
            row.add( Root.COLUMN_DOCUMENT_ID, did.compose() );
            Uri fu = f.getUri();
            row.add( Root.COLUMN_ICON, fu != null ? CA.getDrawableIconId( fu.getScheme() ) : R.mipmap.icon );
        }
        return c;
    }

    private final static String[] DEFAULT_CHILD_PROJECTION =
      new String[]{
        Document.COLUMN_DOCUMENT_ID,
        Document.COLUMN_DISPLAY_NAME,
        Document.COLUMN_SIZE,
        Document.COLUMN_LAST_MODIFIED,
        Document.COLUMN_MIME_TYPE,
        Document.COLUMN_ICON,
        Document.COLUMN_FLAGS
    };

    @Override
    public Cursor queryDocument( String doc_id, String[] projection ) throws FileNotFoundException {
        Log.d( TAG, "queryDocument " + doc_id );
        DocID did = new DocID( doc_id );
        RootCommander rc = getRootCom( did );
        if( rc == null ) return null;
        final MatrixCursor c = new MatrixCursor( projection != null ? projection : DEFAULT_CHILD_PROJECTION );
        if( did.getPath() == null && did.getPos() == null ) {
            rc.toRow( doc_id, c.newRow() );
            return c;
        }
        Item item = rc.getItem( did );
        if( item == null )
            throw new FileNotFoundException( "No item for " + doc_id );
        rc.itemToRow( doc_id, item, c.newRow() );
        return c;
    }

    @Override
    public Cursor queryChildDocuments( String ctr_id, String[] projection, String sortOrder ) throws FileNotFoundException {
        Log.d( TAG, "queryChildDocuments " + ctr_id );
        DocID ctr_did = new DocID( ctr_id );
        RootCommander rc = getRootCom( ctr_did );
        if( rc == null ) return null;
        if( rc.status == Commander.OPERATION_STARTED ) {
            Log.e( TAG, "Previous request still in progress" );
            return null;
        }
        if( rc.status != Commander.OPERATION_COMPLETED  ) {
            MatrixCursor c = new MatrixCursor( projection != null ? projection : DEFAULT_CHILD_PROJECTION ) {
                @Override
                public Bundle getExtras() {
                    Bundle bundle = new Bundle();
                    bundle.putBoolean( DocumentsContract.EXTRA_LOADING, true );
                    return bundle;
                }
            };
            Uri ctr_uri = null, fav_uri = rc.f.getUri();
            String id_path = ctr_did.getPath();
            if( Utils.str( id_path ) ) {
                if( id_path.charAt( 0 ) != '/' )
                    id_path = Utils.mbAddSl( fav_uri.getPath() ) + id_path;
                ctr_uri = fav_uri.buildUpon().path( id_path ).build();
            } else
                ctr_uri = fav_uri;
            Uri ready_uri = DocumentsContract.buildChildDocumentsUri( DOCUMENTS_AUTHORITY, ctr_id );
            rc.setPendingListOperation( ready_uri );
            rc.ca.readSource( ctr_uri, null );
            c.setNotificationUri( cr, ready_uri );
            return c;
        } else {
            Log.d( TAG, "ready? " );
            String base_path = Utils.mbAddSl( rc.f.getUri().getPath() );
            Uri ca_uri = rc.ca.getUri();
            int uri_hash = ca_uri.hashCode();
            ListAdapter la = (ListAdapter)rc.ca;
            int n = la.getCount();
            final MatrixCursor c = new MatrixCursor( projection != null ? projection : DEFAULT_CHILD_PROJECTION );
            for( int i = 1; i < n; i++ ) {
                Object io = la.getItem( i );
                if( io == null ) continue;
                Item item = (Item)io;
                Uri item_uri = item.getUri();
                if( item_uri == null )
                    item_uri = rc.ca.getItemUri( i );
                if( item_uri == null ) {
                    Log.w( TAG, "Cannot get URI for item " + i );
                    continue;
                }
                String item_path = item_uri.getPath();
                if( item_path == null ) {
                    Log.w( TAG, "Cannot get path for item " + i );
                    continue;
                }
                String id_path = null;
                if( base_path != null && item_path.startsWith( base_path ) ) {
                    id_path = item_path.substring( base_path.length() );
                } else
                    id_path = item_path;
                DocID item_did = new DocID();
                item_did.setFID( ctr_did.getFID() ).setPos( i ).setPath( id_path ).setParentHash( uri_hash );
                rc.itemToRow( item_did.compose(), item, c.newRow() );
            }
            rc.status = 0;
            return c;
        }
    }

    @Override
    public ParcelFileDescriptor openDocument( String doc_id, String s_mode, CancellationSignal signal ) throws FileNotFoundException {
        if( BuildConfig.DEBUG ) Log.v( TAG, "openProxy( " + doc_id + " ) " + s_mode );
        DocID did = new DocID( doc_id );
        RootCommander rc = getRootCom( did );
        if( rc == null )
            throw new FileNotFoundException( "Invalid root" );
        Item item = rc.getItem( did );
        if( item == null )
            throw new FileNotFoundException( "No such item" );
        try {
            if( sm == null ) {
                sm = this.getContext().getApplicationContext().getSystemService( StorageManager.class );
                if( sm == null )
                    return null;
            }
            LooperThread lt = new LooperThread();
            lt.start();
            Handler h = lt.getHandler();
            if( h == null ) {
                Log.e( TAG, "No handler" );
                return null;
            }
            int mode = ParcelFileDescriptor.parseMode( s_mode );
            return sm.openProxyFileDescriptor( mode, new DataProxy( rc.ca, item, mode, signal ), h );
        } catch( Exception e ) {
            Log.e( TAG, doc_id, e );
        }
        return null;
    }

    public String renameDocument( String doc_id, String name ) throws FileNotFoundException {
        DocID did = new DocID( doc_id );
        RootCommander rc = getRootCom( did );
        if( rc == null )
            throw new FileNotFoundException( "Invalid root" );
        if( !rc.verifyFolderContext( did ) )
            throw new FileNotFoundException( "Invalid context" );
        rc.ca.renameItem( did.getPos(), name, false );
        did.setPath( null );
        return did.compose();
    }

    public void deleteDocument( String doc_id ) throws FileNotFoundException {
        DocID did = new DocID( doc_id );
        RootCommander rc = getRootCom( did );
        if( rc == null )
            throw new FileNotFoundException( "Invalid root" );
        if( !rc.verifyFolderContext( did ) )
            throw new FileNotFoundException( "Invalid context" );
        SparseBooleanArray cis = new SparseBooleanArray();
        cis.append( did.getPos(), true );
        rc.ca.deleteItems( cis );
    }

    public String createDocument( String ctr_id, String mime, String name ) throws FileNotFoundException {
        if( !DocumentsContract.Document.MIME_TYPE_DIR.equals( mime ) )
            throw new UnsupportedOperationException( "Only folder create is supported" );
        DocID ctr_did = new DocID( ctr_id );
        RootCommander rc = getRootCom( ctr_did );
        if( rc == null )
            throw new FileNotFoundException( "Invalid root" );
        rc.ca.createFolder( name );

        // TODO: review and optimize this:
        Uri new_uri = rc.ca.getUri().buildUpon().appendPath( name ).build();
        String new_path = new_uri.getPath();
        String base_path = Utils.mbAddSl( rc.f.getUri().getPath() );
        String id_path = null;
        if( base_path != null && new_path.startsWith( base_path ) ) {
            id_path = new_path.substring( base_path.length() );
        } else
            id_path = new_path;
        DocID new_did = new DocID();
        new_did.setFID( ctr_did.getFID() ).setPath( id_path );
        return new_did.compose();
    }

    private RootCommander getRootCom( DocID did ) {
        String fid = did.getFID();
        if( fid == null ) {
            Log.e( TAG, "No fid." );
            return null;
        }
        Favorite f = favorites.get( fid );
        if( f == null ) {
            Log.e( TAG, "No such fave with id " + fid );
            return null;
        }
        if( rootCom == null || !fid.equals( rootCom.f.getID() ) )
            rootCom = new RootCommander( f ); // TODO support multiple root Coms at the same time
        if( rootCom.ca == null ) {
            rootCom.ca = CA.CreateAdapterInstance( f.getUri(), getContext() );
            if( rootCom.ca == null ) {
                Log.e( TAG, "Unable to create CA for " + f.getUri() );
                return null;
            }
            rootCom.ca.Init( rootCom );
            rootCom.ca.setCredentials( f.getCredentials() );
        }
        return rootCom;
    }

    private class RootCommander implements Commander {
        private final static String TAG = "RootCommander";
        public Favorite f;
        public CommanderAdapter ca;
        public int status = 0;
        private Uri readyUri;

        public RootCommander( Favorite f ) {
            this.f = f;
        }

        @Override
        public Context getContext() {
            return DocumentsProvider.this.getContext();
        }
        @Override
        public void issue( Intent in, int ret ) {
        }
        @Override
        public void showError( String msg ) {
            Toast.makeText( getContext(), msg, Toast.LENGTH_LONG ).show();
        }
        @Override
        public void showInfo( String msg ) {
            Toast.makeText( getContext(), msg, Toast.LENGTH_LONG ).show();
        }
        @Override
        public void showDialog( int dialog_id ) {
        }
        @Override
        public void Navigate( Uri uri, Credentials crd, String positionTo ) {
        }
        @Override
        public void dispatchCommand( int id ) {
        }
        @Override
        public void Open( Uri uri, Credentials crd ) {
        }
        @Override
        public int getResolution() {
            return 0;
        }
        @Override
        public boolean notifyMe( Message m ) {
            if( BuildConfig.DEBUG )
                Log.v( TAG, "Notification: " + m );
            String string = "";
            if( m.obj instanceof Bundle ) {
                string = ( (Bundle)m.obj ).getString( MESSAGE_STRING );
                Log.d( TAG, "Not: " + m.what + ": " + string );
            }
            if( m.what == OPERATION_COMPLETED ) {
                Log.d( TAG, "Operation completed " + readyUri );
                status = OPERATION_COMPLETED;
                if( readyUri != null ) {
                    DocumentsProvider.this.cr.notifyChange( readyUri, null );
                    readyUri = null;
                }
                return false;
            }
            if( m.what == OPERATION_COMPLETED_REFRESH_REQUIRED ) {
                Log.d( TAG, "Operation completed, user need to refresh " );
                status = OPERATION_COMPLETED;
                    showInfo( getContext().getString( R.string.refresh ) );
                return false;
            }
            if( m.what == OPERATION_FAILED || m.what == OPERATION_FAILED_LOGIN_REQUIRED ) {
                Log.d( TAG, "Operation failed " + readyUri );
                status = OPERATION_FAILED;
                showError( getContext().getString( R.string.failed ) + string );
                return false;
            }
            return false;
        }
        @Override
        public boolean startEngine( Engine e ) {
            Log.d( TAG, "startEngine() " + e );
            e.start();
            return true;
        }
        @Override
        public boolean stopEngine( long task_id ) {
            return false;
        }

        public void setPendingListOperation( Uri ready_uri ) {
            status = Commander.OPERATION_STARTED;
            readyUri = ready_uri;
        }

        public boolean verifyFolderContext( DocID did ) throws FileNotFoundException {
            Integer i_ph = did.getParentHash();
            if( ca == null )
                throw new FileNotFoundException( "No adapter" );
            if( i_ph == null )
                throw new FileNotFoundException( "No parent hash" );
            Uri ca_uri = ca.getUri();
            if( ca_uri == null || ca_uri.hashCode() != i_ph )
                throw new FileNotFoundException( "Wrong folder" );
            Integer i_pos = did.getPos();
            if( i_pos == null )
                throw new FileNotFoundException( "Unknown position" );
            return true;
        }

        public Item getItem( DocID did ) {
            if( ca == null ) {
                Log.e( TAG, "No adapter for " + did );
                return null;
            }
            if( did.getPos() != null ) {
                // TODO: verify that we still in the same location
                Item item = (Item)((ListAdapter)ca).getItem( did.getPos() );
                if( item.uri == null )
                    item.uri = ca.getUri().buildUpon().appendPath( item.name ).build();
                return item;
            } else {
                String id_path = did.getPath();
                if( Utils.str( id_path ) && id_path.charAt( 0 ) != '/' )
                    id_path = Utils.mbAddSl( f.getUri().getPath() ) + id_path;
                Uri ca_uri = ca.getUri();
                Uri item_uri = ca_uri.buildUpon().path( id_path ).build();
                Item item = ca.getItem( item_uri );
                if( item.uri == null )
                    item.uri = item_uri;
                return item;
            }
        }

        public void itemToRow( String doc_id, Item item, MatrixCursor.RowBuilder row ) {
            if( item == null ) {
                Log.e( TAG, "No item!" );
                return;
            }
            Calendar cal = Calendar.getInstance();
            if( item.date != null ) cal.setTime( item.date );
            row.add( Document.COLUMN_DOCUMENT_ID, doc_id );
            row.add( Document.COLUMN_DISPLAY_NAME, item.name );
            row.add( Document.COLUMN_SIZE, item.size );
            row.add( Document.COLUMN_LAST_MODIFIED, cal.getTimeInMillis() );
            row.add( Document.COLUMN_MIME_TYPE, item.dir ? DocumentsContract.Document.MIME_TYPE_DIR : Utils.getMimeByExt( Utils.getFileExt( item.name ) ) );
            row.add( Document.COLUMN_ICON, item.icon_id );
            int flags = 0;
            if( ca != null ) {
                if( ca.hasFeature( CommanderAdapter.Feature.F7 ) && item.dir ) flags |= Document.FLAG_DIR_SUPPORTS_CREATE;
                if( ca.hasFeature( CommanderAdapter.Feature.F2 ) )             flags |= Document.FLAG_SUPPORTS_RENAME;
                if( ca.hasFeature( CommanderAdapter.Feature.F8 ) )             flags |= Document.FLAG_SUPPORTS_DELETE;
            }
            row.add( Document.COLUMN_FLAGS, flags );
        }

        public void toRow( String doc_id, MatrixCursor.RowBuilder row ) {
            row.add( Document.COLUMN_DOCUMENT_ID, doc_id );
            row.add( Document.COLUMN_DISPLAY_NAME, f.getUriString( true ) );
            row.add( Document.COLUMN_MIME_TYPE, DocumentsContract.Document.MIME_TYPE_DIR );
            row.add( Document.COLUMN_FLAGS, Document.FLAG_DIR_SUPPORTS_CREATE );
        }
    }

    static class DocID {
        static final String FID = "f", PATH = "p", POS = "n", HASH = "h";
        private String fid, path;
        private Integer pos, parentHash;
        private Uri u;

        public DocID() {
        }

        public DocID( String s ) {
            u = Uri.parse( s );
        }

        public String toString() {
            return compose();
        }

        public String compose() {
            Uri.Builder ub = new Uri.Builder();
            if( fid  == null ) getFID();
            if( path == null ) getPath();
            if( pos  == null ) getPos();
            if( fid  != null ) ub.appendQueryParameter( FID, fid );
            if( path != null ) ub.appendQueryParameter( PATH, path );
            if( pos  != null ) ub.appendQueryParameter( POS, String.valueOf( pos ) );
            if( parentHash != null ) ub.appendQueryParameter( HASH, Integer.toHexString( parentHash ) );
            return ub.build().toString();
        }

        public DocID setFID( String fid ) {
            this.fid = fid;
            return this;
        }

        public DocID setPath( String path ) {
            this.path = path;
            return this;
        }

        public DocID setPos( int pos ) {
            this.pos = pos;
            return this;
        }

        public DocID setParentHash( int hash ) {
            this.parentHash = hash;
            return this;
        }

        public String getFID() {
            if( fid  == null )
                fid = get( FID );
            return fid;
        }

        public String getPath() {
            if( path == null )
                path = get( PATH );
            return path;
        }

        public Integer getPos() {
            if( pos == null ) {
                String s_pos = get( POS );
                try {
                    if( s_pos != null )
                        pos = Integer.parseInt( s_pos );
                } catch( Exception ex ) {
                    Log.e( TAG, "Invalid pos: " + s_pos, ex );
                }
            }
            return pos;
        }

        public Integer getParentHash() {
            if( parentHash == null ) {
                String s_hash = get( HASH );
                try {
                    if( s_hash != null ) {
                        parentHash = (int)Long.parseLong( s_hash, 16 );
                    }
                } catch( Exception ex ) {
                    Log.e( TAG, "Invalid hash: " + s_hash, ex );
                }
            }
            return parentHash;
        }

        public String get( String what ) {
            if( u == null )
                return null;
            return u.getQueryParameter( what );
        }
    }
}
