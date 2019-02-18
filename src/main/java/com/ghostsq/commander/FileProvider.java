package com.ghostsq.commander;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

import com.ghostsq.commander.adapters.CA;
import com.ghostsq.commander.adapters.CommanderAdapter;
import com.ghostsq.commander.adapters.CommanderAdapter.Item;
import com.ghostsq.commander.adapters.SAFAdapter;
import com.ghostsq.commander.utils.Credentials;
import com.ghostsq.commander.utils.ForwardCompat;
import com.ghostsq.commander.utils.Utils;

import android.annotation.SuppressLint;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.os.ParcelFileDescriptor.AutoCloseInputStream;
import android.os.ParcelFileDescriptor.AutoCloseOutputStream;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;

public class FileProvider extends ContentProvider {
    private static final String TAG = "FileProvider";
//    public static final String URI_PREFIX = "content://com.ghostsq.commander";
    public  static final String AUTHORITY = BuildConfig.APPLICATION_ID;
    private static final String CA_MODE_SIG   = "CA";
    private static final int MODE_SEG = 0, MIME_SEG = 1, URI_SEG = 2, SEG_NUM = 3;

    public final static Uri makeURI( String path ) {
        Uri.Builder ub = new Uri.Builder();
        ub.scheme( "content" ).authority( AUTHORITY ).path( path );
        return ub.build(); 
    }
    public final static Uri makeURI( Uri u, String mime ) {
        Uri.Builder ub = new Uri.Builder();
        String us = u.toString();
        ub.scheme( "content" ).authority( AUTHORITY )
        .appendPath( CA_MODE_SIG )
        .appendQueryParameter( "URI", Base64.encodeToString( us.getBytes(), Base64.URL_SAFE ) )
        .appendQueryParameter( "MIME", mime );
        return ub.build();
    }
    
    private final static boolean isCAmode( Uri uri ) {
        List<String> ps = uri.getPathSegments();
        return ps != null && ps.size() == 1 && CA_MODE_SIG.equalsIgnoreCase( ps.get( 0 ) );
    }
    
    private final static Uri getEnclosedUri( Uri uri ) {
        String enc_uri_s = uri.getQueryParameter( "URI" );
        if( !Utils.str( enc_uri_s ) ) return null;
        byte[] ub = Base64.decode( enc_uri_s, Base64.URL_SAFE );
        String us = new String( ub );
        Log.d( TAG, "Got enclosed URI: " + us );
        return Uri.parse( us );
    }

    public static void storeCredentials( Context ctx, Credentials crd, Uri uri ) {
        crd.storeCredentials( ctx, FileProvider.class.getSimpleName(), uri );
    }

    public static Credentials restoreCredentials( Context ctx, Uri uri ) {
        return Credentials.restoreCredentials( ctx, FileProvider.class.getSimpleName(), uri );
    }
    
    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType( Uri uri ) {
        String file_name = null;
        if( isCAmode( uri ) ) {
            String mime = uri.getQueryParameter( "MIME" );
            if( Utils.str( mime ) )
                return mime;
            Uri eu = getEnclosedUri( uri );
            if( eu == null ) return null;
            file_name = eu.getLastPathSegment();
        } else {
            file_name = uri.getLastPathSegment();
        }
        String ext  = Utils.getFileExt( file_name );
        return Utils.getMimeByExt( ext );
    }

    @Override
    public Cursor query( Uri uri, String[] fields, String sel, String[] sel_args, String sort ) {
        try {
            Log.v( TAG, "query( " + uri + " )" );
            if( !AUTHORITY.equals( uri.getAuthority() ) )
                throw new RuntimeException( "Unsupported URI" );
            if( isCAmode( uri ) ) {
                Uri enclosed_uri = getEnclosedUri( uri );
                CommanderAdapter ca = null;
                MatrixCursor c = new MatrixCursor( fields );
                MatrixCursor.RowBuilder row = c.newRow();
                for( String col : fields ) {
                    if( MediaStore.MediaColumns.DATA.equals( col ) ) {
                        //row.add( enclosed_uri );
                    } else if( MediaStore.MediaColumns.MIME_TYPE.equals( col ) ) {
                        row.add( getType( uri ) );
                    } else if( MediaStore.MediaColumns.DISPLAY_NAME.equals( col ) ) {
                        row.add( enclosed_uri.getLastPathSegment() );
                    } else if( MediaStore.MediaColumns.TITLE.equals( col ) ) {
                        row.add( enclosed_uri.getLastPathSegment() );
                    } else if( MediaStore.MediaColumns.WIDTH.equals( col ) ) {
                        row.add( 100 );
                    } else if( MediaStore.MediaColumns.HEIGHT.equals( col ) ) {
                        row.add( 100 );
                    } else if( MediaStore.MediaColumns.SIZE.equals( col ) ) {
                        if( ca == null ) ca = CreateCA( enclosed_uri );
                        Item item = ca.getItem( enclosed_uri );
                        row.add( item == null ? 0L : item.size );
                    } else {
                        // Unsupported or unknown columns are filled up with null
                        row.add(null);
                    }
                }            
                return c;
            }
            
            if( fields == null || fields.length == 0) {
                fields = new String [] {
                    MediaStore.MediaColumns.DATA,
                    MediaStore.MediaColumns.MIME_TYPE,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.SIZE };
            } 
            MatrixCursor c = new MatrixCursor( fields );
            MatrixCursor.RowBuilder row = c.newRow();
            File f = new File( uri.getPath() );
            if( !f.exists() || !f.isFile() )
                throw new RuntimeException( "No file name specified: " + uri );
            
            for( String col : fields ) {
                if( MediaStore.MediaColumns.DATA.equals( col ) ) {
                    row.add( f.getAbsolutePath() );
                } else if( MediaStore.MediaColumns.MIME_TYPE.equals( col ) ) {
                    row.add( getType( uri ) );
                } else if( MediaStore.MediaColumns.DISPLAY_NAME.equals( col ) ) {
                    row.add( f.getName() );
                } else if( MediaStore.MediaColumns.SIZE.equals( col ) ) {
                    row.add( f.length() );
                } else {
                    // Unsupported or unknown columns are filled up with null
                    row.add(null);
                }
            }            
            return c;
        } catch( Exception e ) {
            Log.e( TAG, "Can't provide for query " + uri, e );
        }
        return null;
    }

    class TransferThread extends Thread {
        InputStream  in;
        OutputStream out;
        Uri uri;

        TransferThread( InputStream in, Uri uri ) {
            this.in  = in;
            this.uri = uri;
        }

        TransferThread( Uri uri , OutputStream out) {
            this.out = out;
            this.uri = uri;
        }

        @Override
        public void run() {
            CommanderAdapter ca = FileProvider.this.CreateCA( uri );
            boolean ca_is_in = in == null && out != null;
            if( ca_is_in ) {
                in = ca.getContent( uri );
                if( in == null ) {
                    Log.e( TAG, "Can't get the input stream of " + uri );
                    return;
                }
            } else {
                out = ca.saveContent( uri );
                if( out == null ) {
                    Log.e( TAG, "Can't get the output stream of " + uri );
                    return;
                }
            }

            byte[] buf = new byte[4096];
            int len = 0, has_read;
            Log.d( FileProvider.TAG, "Transfer Thread is running" );
            try {
                while ((has_read = in.read(buf)) > 0) {
                    Log.d( TAG, "Transfer Thread has read " + has_read + " bytes" );
                    out.write( buf, 0, has_read );
                    len += has_read;
                }
                Log.d( FileProvider.TAG, "Bytes read: " + len );
                out.flush();
                if( ca_is_in ) {
                    ca.closeStream( in );
                    out.close();
                } else {
                    in.close();
                    ca.closeStream( out );
                }
            } catch(IOException e) {
                Log.e( FileProvider.TAG, "Exception transferring file. Were able to read bytes " + len, e );
            }
        }
    }    

    private CommanderAdapter CreateCA( Uri u ) { 
        CommanderAdapter ca = CA.CreateAdapterInstance( u, getContext().getApplicationContext(), this.getClass().getClassLoader() );
        if( ca == null )
            return null;
        ca.Init( null );
        String ui = u.getUserInfo();
        if( ui != null ) {
            Credentials credentials = restoreCredentials( getContext(), u );
            if( credentials != null ) {
                ca.setCredentials( credentials );
                u = Utils.updateUserInfo( u, null );
            }
        }
        ca.setUri( u );
        return ca;
    }
    
    @Override
    public ParcelFileDescriptor openFile( Uri uri, String access_mode ) throws FileNotFoundException {
        Log.v( TAG, "openFile( " + uri + " ) " + access_mode );
        if( !isCAmode( uri ) )
            return openLocalFile( uri, access_mode );
        Uri enclosed_uri = getEnclosedUri( uri );
        String scheme = enclosed_uri.getScheme();
        if( !Utils.str(scheme) || "file".equals( scheme ) )
            return openLocalFile( enclosed_uri, access_mode );
        try {
            Log.d( TAG, "Creating a pipe" );
            ParcelFileDescriptor[] pipe = android.os.Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT ?
                    ForwardCompat.createReliablePipe() : ParcelFileDescriptor.createPipe();
            if( "r".equals( access_mode ) ) {
                OutputStream os = new AutoCloseOutputStream( pipe[1] );
                new TransferThread( enclosed_uri, os ).start();
                Log.d( TAG, "Transfer Thread has been started" );
                return pipe[0];
            }
            if( "w".equals( access_mode ) ) {
                InputStream is = new ParcelFileDescriptor.AutoCloseInputStream( pipe[0] );
                Log.d( TAG, "Transfer Thread has been started" );
                new TransferThread( is, enclosed_uri ).start();
                return pipe[1];
            }
        }
        catch (IOException e) {
          Log.e(getClass().getSimpleName(), "Exception opening pipe to " + enclosed_uri.toString(), e);
        }
        return null;
    }

    private final ParcelFileDescriptor openLocalFile( Uri uri, String access_mode ) throws FileNotFoundException {
        try {
            File file = new File( uri.getPath() );
            if( !file.exists() ) {
                if( "w".equals( access_mode ) )
                    file.createNewFile();
                else
                    throw new FileNotFoundException();
            }
            int pfd_mode = 0;
            if( Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT )
                pfd_mode = ForwardCompat.parseFileDescriptorMode( access_mode );
            ParcelFileDescriptor parcel = ParcelFileDescriptor.open( file, pfd_mode );
            return parcel;
        } catch( IOException e ) {
            Log.e( TAG, access_mode + ": " + uri, e );
        }
        return null;
    }

    @Override
    public int update( Uri uri, ContentValues contentvalues, String s, String[] as ) {
        return 0;
    }

    @Override
    public int delete( Uri uri, String s, String[] as ) {
        return 0;
    }

    @Override
    public Uri insert( Uri uri, ContentValues contentvalues ) {
        return null;
    }
}
