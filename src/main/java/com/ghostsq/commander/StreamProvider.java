package com.ghostsq.commander;

import android.annotation.TargetApi;
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.ParcelFileDescriptor.AutoCloseInputStream;
import android.os.ParcelFileDescriptor.AutoCloseOutputStream;
import android.os.ProxyFileDescriptorCallback;
import android.os.storage.StorageManager;
import android.system.ErrnoException;
import android.system.OsConstants;
import android.util.Log;

import com.ghostsq.commander.adapters.CA;
import com.ghostsq.commander.adapters.CommanderAdapter;
import com.ghostsq.commander.adapters.CommanderAdapter.Item;
import com.ghostsq.commander.utils.Credentials;
import com.ghostsq.commander.utils.Utils;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

import static android.provider.MediaStore.MediaColumns;

public class StreamProvider extends ContentProvider {
    private static final String TAG = "StreamProvider";
    public  static final String AUTHORITY = BuildConfig.APPLICATION_ID + ".StreamProvider";
    private static final String CA_MODE_SIG = "CA";
    private StorageManager          sm;
    private static int              key;
    private static Uri              caUri = null;
    private static String           mime = null, itemName = null;
    private static CommanderAdapter caInstance = null;
    private static int              imgWidth, imgHeight;
    private static long             itemSize = -1;

    public final static void init() {
        StreamProvider.key = 0;
        StreamProvider.caUri = null;
        StreamProvider.mime = null;
        StreamProvider.caInstance = null;
        StreamProvider.itemName = null;
        StreamProvider.imgWidth  = -1;
        StreamProvider.imgHeight = -1;
        StreamProvider.itemSize  = -1;
    }

    public final static Uri put( Uri ca_uri, String name, String mime, long size ) {
        init();
        StreamProvider.key = Math.abs( ca_uri.hashCode() );
        StreamProvider.caUri = ca_uri;
        StreamProvider.itemName = name;
        StreamProvider.itemSize = size;
        StreamProvider.mime = mime;

        Uri.Builder ub = new Uri.Builder();
        ub.scheme( ContentResolver.SCHEME_CONTENT ).authority( AUTHORITY )
            .appendPath( CA_MODE_SIG ).appendPath( String.valueOf( key ) );
        return ub.build();
    }
    
    public static Uri getSavedUri( Uri content_uri ) {
        List<String> ps = content_uri.getPathSegments();
        if( ps == null || ps.size() < 2 )
            return null;
        int uri_key = Integer.parseInt( ps.get( 1 ) );
        if( uri_key != key ) {
            Log.e( TAG, "Keys don't match!" );
            return null;
        }
        return caUri;
    }

    public static void storeCredentials( Context ctx, Credentials crd, Uri uri ) {
        crd.storeCredentials( ctx, StreamProvider.class.getSimpleName(), uri );
    }

    public static Credentials restoreCredentials( Context ctx, Uri uri ) {
        return Credentials.restoreCredentials( ctx, StreamProvider.class.getSimpleName(), uri );
    }
    
    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType( Uri uri ) {
        Log.d( TAG, "getType( " + uri + " ) " );
        Uri u = getSavedUri( uri );
        if( u == null ) {
            Log.e( TAG, "No saved URI for " + uri );
            return null;
        }
        Log.d( TAG, StreamProvider.mime );
        return StreamProvider.mime;
    }

    @Override
    public Cursor query( Uri uri, String[] fields, String sel, String[] sel_args, String sort ) {
        return query( uri, fields, sel, sel_args, sort, null );
    }

    @Override
    public Cursor query( Uri uri, String[] fields, String sel, String[] sel_args, String sort, CancellationSignal cancellation ) {
        try {
            Log.d( TAG, "query( " + uri + " ) " + Utils.join( fields, "," ) );
            if( !AUTHORITY.equals( uri.getAuthority() ) )
                throw new RuntimeException( "Unsupported URI" );
            Uri ca_uri = getSavedUri( uri );
            if( ca_uri == null )
                return null;
            Item item = null;
            if( fields == null )
                fields = new String[] { MediaColumns.DISPLAY_NAME, MediaColumns.TITLE, MediaColumns.SIZE };
            MatrixCursor c = new MatrixCursor( fields );
            MatrixCursor.RowBuilder row = c.newRow();
            for( String col : fields ) {
                if( MediaColumns.MIME_TYPE.equals( col ) ) {
                    row.add( StreamProvider.mime );
                } else if( MediaColumns.DISPLAY_NAME.equals( col ) ||
                           MediaColumns.TITLE.equals( col )) {
                    if( StreamProvider.itemName == null ) {
                        if( item == null ) {
                            if( StreamProvider.caInstance == null )
                                StreamProvider.caInstance = CreateCA( ca_uri );
                            item = StreamProvider.caInstance.getItem( ca_uri );
                        }
                        if( item != null ) {
                            StreamProvider.itemName = item.name;
                            StreamProvider.itemSize = item.size;
                        }
                    } else
                        Log.d( TAG, "Cached item name: " + StreamProvider.itemName );
                    row.add( StreamProvider.itemName );
                } else if( MediaColumns.SIZE.equals( col ) ) {
                    if( StreamProvider.itemSize < 0 ) {
                        if( item == null ) {
                            if( StreamProvider.caInstance == null )
                                StreamProvider.caInstance = CreateCA( ca_uri );
                            item = StreamProvider.caInstance.getItem( ca_uri );
                        }
                        if( item != null )
                            StreamProvider.itemSize = item.size;
                    } else
                        Log.d( TAG, "Cached item size: " + StreamProvider.itemSize );
                    row.add( StreamProvider.itemSize );
                } else if( MediaColumns.WIDTH.equals( col ) ||
                           MediaColumns.HEIGHT.equals( col ) ) {
                    if( StreamProvider.imgHeight < 0 || StreamProvider.imgWidth < 0 ) {
                        if( StreamProvider.caInstance == null ) StreamProvider.caInstance = CreateCA( ca_uri );
                        InputStream is = StreamProvider.caInstance.getContent( ca_uri );
                        if( is != null ) {
                            BitmapFactory.Options bfo = new BitmapFactory.Options();
                            bfo.inJustDecodeBounds = true;
                            bfo.outWidth = 0;
                            bfo.outHeight = 0;
                            Bitmap bitmap = BitmapFactory.decodeStream( is, null, bfo );
                            StreamProvider.imgHeight = bfo.outHeight;
                            StreamProvider.imgWidth = bfo.outWidth;
                            StreamProvider.caInstance.closeStream( is );
                        }
                    }
                    row.add( MediaColumns.WIDTH.equals( col ) ? StreamProvider.imgWidth : StreamProvider.imgHeight );
                    Log.d( TAG, "img w:" + StreamProvider.imgWidth );
                    Log.d( TAG, "img h:" + StreamProvider.imgHeight );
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
        ParcelFileDescriptor  in;
        ParcelFileDescriptor out;
        Uri uri;
        CancellationSignal cancellation;

        TransferThread( ParcelFileDescriptor in, Uri uri, CancellationSignal cancellation ) {
            this.in  = in;
            this.uri = uri;
            this.cancellation = cancellation;
        }

        TransferThread( Uri uri, ParcelFileDescriptor out, CancellationSignal cancellation ) {
            this.out = out;
            this.uri = uri;
            this.cancellation = cancellation;
        }

        @Override
        public void run() {
            if( cancellation != null && cancellation.isCanceled() ) {
                Log.w( TAG, "Cancelled!" );
                try {
                    if(  in != null )  in.close();
                    if( out != null ) out.close();
                } catch( IOException e ) {
                    Log.e( TAG, "", e );
                }
                return;
            }
            CommanderAdapter ca = StreamProvider.this.CreateCA( uri );
            boolean ca_is_in = in == null && out != null;
            InputStream  is = null;
            OutputStream os = null;
            if( ca_is_in ) {
                os = new AutoCloseOutputStream( out );
                is = ca.getContent( uri );
                if( is == null ) {
                    try {
                        out.closeWithError( "Can't read from " + uri );
                    } catch( IOException e ) {
                        Log.e( TAG, uri.toString(), e );
                    }
                    Log.e( TAG, "Can't get the input stream of " + uri );
                    return;
                }
            } else {
                is = new AutoCloseInputStream( in );
                os = ca.saveContent( uri );
                if( os == null ) {
                    try {
                        in.closeWithError( "Can't write to " + uri );
                    } catch( IOException e ) {
                        Log.e( TAG, uri.toString(), e );
                    }
                    Log.e( TAG, "Can't get the output stream of " + uri );
                    return;
                }
            }
            final int MAX_CHUNK = 131072;
            byte[] buf = new byte[MAX_CHUNK];
            int len = 0, has_read;
            Log.d( StreamProvider.TAG, "Transfer Thread is running" );
            try {
                int chunk = 10240;
                while( (has_read = is.read( buf, 0, chunk )) > 0 ) {
                    //Log.d( TAG, "Transfer Thread has read " + has_read + " bytes" );
                    if( out != null )
                        out.checkError();
                    os.write( buf, 0, has_read );
                    len += has_read;
                    if( cancellation != null && cancellation.isCanceled() ) {
                        Log.w( TAG, "Cancelled in the middle!" );
                        return;
                    }
                    if( chunk < MAX_CHUNK ) chunk *= 2;
                    if( chunk > MAX_CHUNK ) chunk = MAX_CHUNK;
                }
                Log.d( StreamProvider.TAG, "Bytes read: " + len );
                os.flush();
            } catch( IOException e ) {
                Log.e( StreamProvider.TAG, "Exception transferring file. Were able to read bytes " + len, e );
            } finally {
                try {
                    if( ca_is_in ) {
                        ca.closeStream( is );
                        os.close();
                    } else {
                        is.close();
                        ca.closeStream( os );
                    }
                } catch( IOException e ) {
                    Log.e( TAG, uri.toString(), e );
                }
            }
        }
    }    

    private final CommanderAdapter CreateCA( Uri u ) {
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
        if( Build.VERSION.SDK_INT >= Build.VERSION_CODES.O )
            return openProxy( uri, access_mode );
        else
            return openPipe( uri, access_mode, null );
    }

    @Override
    @TargetApi(Build.VERSION_CODES.KITKAT)
    public ParcelFileDescriptor openFile( Uri uri, String access_mode, CancellationSignal cancellation ) throws FileNotFoundException {
        if( Build.VERSION.SDK_INT >= Build.VERSION_CODES.O )
            return openProxy( uri, access_mode );
        else
            return openPipe( uri, access_mode, cancellation );
    }

    @TargetApi(Build.VERSION_CODES.O)
    class DataProxy extends ProxyFileDescriptorCallback {
        private CommanderAdapter ca;
        private Uri              itemUri;
        private int              mode = 0;
        private InputStream      is;
        private OutputStream     os;
        private long             isPos = 0;
        public DataProxy( CommanderAdapter ca, Uri itemUri, int mode ) {
            this.ca = ca;
            this.itemUri = itemUri;
            this.mode = mode;
        }
        @Override
        public long onGetSize() throws ErrnoException {
            Log.d( TAG, Thread.currentThread().getId() + " onGetSize()" );
            if( StreamProvider.this.itemSize < 0 ) {
                Item item = ca.getItem( itemUri );
                if( item == null )
                    throw new ErrnoException("onGetSize", OsConstants.ENOENT);
                StreamProvider.this.itemSize = item.size;
            }
            Log.d( TAG, Thread.currentThread().getId() + " got size: " + StreamProvider.this.itemSize );
            return StreamProvider.this.itemSize;
        }
        @Override
        public int onRead( long offset, int size, byte[] data ) throws ErrnoException {
            //Log.d( TAG, Thread.currentThread().getId() + " onRead(" + offset + ", " + size + ", " + data.length + ") cur pos=" + isPos );
            if( ( mode & ParcelFileDescriptor.MODE_READ_ONLY ) == 0 )
                throw new ErrnoException( "onRead", OsConstants.EINVAL );
            try {
                if( this.is != null && offset != this.isPos ) {
                    int d = (int)(offset - this.isPos);
                    if( d > 0 && d < data.length ) {
                        Log.v( TAG, "Skipping bytes: " + d );
                        readData( d, data );
                    } else {
                        Log.d( TAG, Thread.currentThread().getId() + " closing old stream" );
                        ca.closeStream( this.is );
                        this.is = null;
                    }
                }
                if( this.is == null ) {
                    Log.d( TAG, Thread.currentThread().getId() + " creating a new stream" );
                    this.is = ca.getContent( itemUri, offset );
                    this.isPos = offset;
                }
                if( this.is == null ) {
                    Log.e( TAG, Thread.currentThread().getId() + " No content stream for: " + itemUri );
                    throw new ErrnoException( "onRead", OsConstants.EBADF );
                }
                return readData( size, data );
            } catch( IOException e ) {
                Log.e( TAG, "Failed to read the content of: " + itemUri, e );
                throw new ErrnoException( "onRead", OsConstants.EIO );
            }
        }

        private final int readData( int size, byte[] data ) throws IOException {
                int total_read = 0, remained = size;
                while( true ) {
                    int has_read = is.read( data, total_read, remained );
                    //Log.d( TAG, "Has read: " + has_read + " of requested " + remained + ", total: " + (total_read+has_read) );
                    if( has_read <= 0 )
                        break;
                    this.isPos += has_read;
                    total_read += has_read;
                    if( total_read == size )
                        break;
                    if( total_read > size ) {
                        Log.e( TAG, "Overreading!" );
                        break;
                    }
                    remained = size - total_read;
                }
                return total_read;
        }

        @Override
        public int onWrite(long offset, int size, byte[] data) throws ErrnoException {
            Log.d( TAG, Thread.currentThread().getId() + " onWrite(" + offset + ", " + size + ", " + data.length + ") cur pos=" + isPos );
            if( ( mode & ParcelFileDescriptor.MODE_WRITE_ONLY ) == 0 )
                throw new ErrnoException( "onWrite", OsConstants.EINVAL );
            try {
                if( this.os == null ) {
                    Log.d( TAG, "creating a new stream" );
                    this.os = ca.saveContent( itemUri );
                }
                if( this.os == null ) {
                    Log.e( TAG, "No content saving stream for: " + itemUri );
                    throw new ErrnoException( "onWrite", OsConstants.EBADF );
                }
                // TODO: check the correctness of the offset value
                os.write( data, 0, size );
                return size;
            } catch( IOException e ) {
                Log.e( TAG, "Failed to write the content of: " + itemUri, e );
                throw new ErrnoException( "onWrite", OsConstants.EIO );
            }
        }
        @Override
        public void onFsync() throws ErrnoException {
            if( os == null )
                throw new ErrnoException("onFsync", OsConstants.EINVAL);
            try {
            os.flush();
            } catch( IOException e ) {
                Log.e( TAG, "Failed to flush", e );
                throw new ErrnoException( "onWrite", OsConstants.EIO );
            }
        }
        @Override
        public void onRelease() {
            Log.d( TAG, "onRelease()" );
            if( this.is != null  ) {
                ca.closeStream( this.is );
                this.is = null;
            }
            if( this.os != null  ) {
                ca.closeStream( this.os );
                this.os = null;
            }
            Looper l = Looper.myLooper();
            if( l != null )
                l.quitSafely();
        }
    }

    static class LooperThread extends Thread {
        public Handler mHandler;

        LooperThread() {
            super();
            setName( TAG + ".LooperThread" );
        }

        public final Handler getHandler() {
            try {
                while( true ) {
                    synchronized( this ) {
                        if( mHandler != null )
                            return mHandler;
                    }
                    Thread.sleep( 10 );
                }
            } catch( InterruptedException ignored ) {}
            return null;
        }

        public void run() {
            Looper.prepare();
            synchronized( this ) {
                mHandler = new Handler();
            }
            Looper.loop();
        }
    }
    
    @TargetApi(Build.VERSION_CODES.O)
    private final ParcelFileDescriptor openProxy( Uri uri, String access_mode ) throws FileNotFoundException {
        Log.v( TAG, "openProxy( " + uri + " ) " + access_mode );
        try {
            LooperThread lt = new LooperThread();
            lt.start();
            Uri ca_uri = getSavedUri( uri );
            CommanderAdapter ca = StreamProvider.this.CreateCA( ca_uri );
            if( ca == null )
                return null;
            if( this.sm == null )
                sm = this.getContext().getApplicationContext().getSystemService( StorageManager.class );
            int mode = ParcelFileDescriptor.parseMode( access_mode );
            Handler h = lt.getHandler();
            if( h == null ) {
                Log.e( TAG, "No handler" );
                return null;
            }
            return sm.openProxyFileDescriptor( mode, new DataProxy( ca, ca_uri, mode ), h );
        } catch( Exception e ) {
            Log.e( TAG, " " + uri.toString(), e );
        }
        return null;
    }

    private final ParcelFileDescriptor openPipe( Uri uri, String access_mode, CancellationSignal cancellation ) throws FileNotFoundException {
        Log.v( TAG, "openFile( " + uri + " ) " + access_mode + (cancellation != null ? " with" : " without") + " cancellation" );
        Uri ca_uri = getSavedUri( uri );
        String scheme = ca_uri.getScheme();
        if( !Utils.str(scheme) || "file".equals( scheme ) )
            return openLocalFile( ca_uri, access_mode );
        try {
            Log.d( TAG, "Creating a pipe" );
//            ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createReliablePipe();
            ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createReliableSocketPair();
            if( "r".equals( access_mode ) ) {
                new TransferThread( ca_uri, pipe[1], cancellation ).start();
                Log.d( TAG, "Transfer Thread has been started" );
                return pipe[0];
            }
            if( "w".equals( access_mode ) ) {
                Log.d( TAG, "Transfer Thread has been started" );
                new TransferThread( pipe[0], ca_uri, cancellation ).start();
                return pipe[1];
            }
        }
        catch( IOException e ) {
            Log.e( TAG, "Exception opening pipe to " + ca_uri.toString(), e );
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
            int pfd_mode = ParcelFileDescriptor.parseMode( access_mode );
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
