package com.ghostsq.commander;

import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.util.Log;

import com.ghostsq.commander.utils.Utils;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

import static android.provider.MediaStore.MediaColumns;

public class FileProvider extends ContentProvider {
    private static final String TAG = "FileProvider";
    public  static final String AUTHORITY = BuildConfig.APPLICATION_ID + ".FileProvider";
    private int imgWidth, imgHeight;

    public final static Uri makeURI( String path ) {
        Uri.Builder ub = new Uri.Builder();
        ub.scheme( ContentResolver.SCHEME_CONTENT ).authority( AUTHORITY ).path( path );
        return ub.build(); 
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType( Uri uri ) {
        Log.d( TAG, "getType( " + uri + " ) " );
        String file_name = uri.getLastPathSegment();
        String ext  = Utils.getFileExt( file_name );
        return Utils.getMimeByExt( ext );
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
            if( fields == null || fields.length == 0) {
                fields = new String [] {
                    MediaColumns.DATA,
                    MediaColumns.MIME_TYPE,
                    MediaColumns.DISPLAY_NAME,
                    MediaColumns.SIZE };
            } 
            MatrixCursor c = new MatrixCursor( fields );
            MatrixCursor.RowBuilder row = c.newRow();
            File f = new File( uri.getPath() );
            if( !f.exists() || !f.isFile() )
                throw new RuntimeException( "No file name specified: " + uri );
            
            for( String col : fields ) {
                if( MediaColumns.DATA.equals( col ) ) {
                    row.add( f.getAbsolutePath() );
                } else if( MediaColumns.MIME_TYPE.equals( col ) ) {
                    row.add( getType( uri ) );
                } else if( MediaColumns.DISPLAY_NAME.equals( col ) ) {
                    row.add( f.getName() );
                } else if( MediaColumns.SIZE.equals( col ) ) {
                    row.add( f.length() );
                } else if( MediaColumns.WIDTH.equals( col ) ||
                           MediaColumns.HEIGHT.equals( col ) ) {
                    if( imgHeight < 0 || imgWidth < 0 ) {
                        BitmapFactory.Options bfo = new BitmapFactory.Options();
                        bfo.inJustDecodeBounds = true;
                        bfo.outWidth = 0;
                        bfo.outHeight = 0;
                        Bitmap bitmap = BitmapFactory.decodeFile( f.getAbsolutePath(), bfo );
                        imgHeight = bfo.outHeight;
                        imgWidth = bfo.outWidth;
                    }
                    row.add( MediaColumns.WIDTH.equals( col ) ? imgWidth : imgHeight );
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

    @Override
    public ParcelFileDescriptor openFile( Uri uri, String access_mode ) throws FileNotFoundException {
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
