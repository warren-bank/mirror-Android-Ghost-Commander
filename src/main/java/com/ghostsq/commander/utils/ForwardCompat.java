package com.ghostsq.commander.utils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.ghostsq.commander.R;
import com.ghostsq.commander.adapters.CommanderAdapter;
import com.ghostsq.commander.adapters.HomeAdapter;

import android.annotation.TargetApi;
import android.app.ActionBar;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.VectorDrawable;
import android.os.Build;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.os.Parcelable;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.util.Log;
import android.view.ViewConfiguration;
import android.widget.Toast;
import android.media.ExifInterface;

public class ForwardCompat
{
    // to remove in the future. Left here to be compatible with old plugins
    public static void setFullPermissions( File file ) {
        file.setWritable( true, false );
        file.setReadable( true, false );
    }

    @TargetApi(Build.VERSION_CODES.N)
    public static ExifInterface getExifInterfaceFromStream( InputStream is ) {
        try {
            return new ExifInterface( is );
        } catch( IOException e ) {
            Log.e( "getExifI.F.S.()", "", e );
        }
        return null;
    }

    @TargetApi(Build.VERSION_CODES.JELLY_BEAN)
    public static Notification buildNotification( Context ctx, String title, String text, PendingIntent pi, String ch_id ) {
        Notification.Builder nb;
        if( Build.VERSION.SDK_INT >= Build.VERSION_CODES.O )
            nb = new Notification.Builder( ctx, ch_id );
        else
            nb = new Notification.Builder( ctx );
        Bitmap large_icon = BitmapFactory.decodeResource( ctx.getResources(), R.drawable.icon );
        return nb.setContentTitle( title )
                 .setContentText( text )
                 .setSmallIcon( Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP ? R.drawable.not_icon : R.drawable.icon )
                 .setLargeIcon( large_icon )
                 .setContentIntent( pi )
                 .build();
    }

    @TargetApi(Build.VERSION_CODES.O)
    public  static void createNotificationChannel( NotificationManager n_m, String c_id, String ch_name, String  ch_descr, int ch_importance ) {
        NotificationChannel channel = new NotificationChannel( c_id, ch_name, ch_importance );
        channel.setDescription( ch_descr );
        if( ch_importance > NotificationManager.IMPORTANCE_DEFAULT )
            channel.setLockscreenVisibility( Notification.VISIBILITY_PUBLIC );
        n_m.createNotificationChannel( channel );
    }

    @TargetApi(Build.VERSION_CODES.KITKAT)
    public static String[] getStorageDirs( Context ctx ) {
        File[] ff = ctx.getExternalFilesDirs( "external" );
        if( ff == null ) return null;
        String [] res = new String[ff.length];
        for( int i = 0; i < ff.length; i++ ) {
            if( ff[i] == null ) continue;
            String path = ff[i].getAbsolutePath();
            if( path == null ) continue;
            Log.d( "getStorageDirs", path );
            int pos = path.indexOf( "Android" );
            if( pos < 0 ) {
                Log.e( "getStorageDirs", "Unknown path " + path );
                continue;
            }
            res[i] = path.substring( 0, pos );
        }
        return res;
    }

    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    public static File getCodeCacheDir( Context ctx ) {
        return ctx.getCodeCacheDir();
    }

    @TargetApi(Build.VERSION_CODES.KITKAT)
    public static int parseFileDescriptorMode( String mode ) {
        return ParcelFileDescriptor.parseMode( mode );
    }

    @TargetApi(Build.VERSION_CODES.KITKAT)
    public static ParcelFileDescriptor[] createReliablePipe() throws IOException {
        return ParcelFileDescriptor.createReliablePipe();
    }

    @TargetApi(Build.VERSION_CODES.N)
    public static File getVolumeDirectory( StorageVolume volume ) {
        try {
            Field f = StorageVolume.class.getDeclaredField( "mPath" );
            f.setAccessible( true );
            return (File)f.get( volume );
        } catch( Exception e ) {
            // This shouldn't fail, as mPath has been there in every version
            throw new RuntimeException( e );
        }
    }

    @TargetApi(Build.VERSION_CODES.N)
    public static void getVolumeItems( Context ctx, ArrayList<CommanderAdapter.Item> ia, ArrayList<String> ext_paths ) {
        StorageManager sm = ctx.getSystemService( StorageManager.class );
        List<StorageVolume> volumes = sm.getStorageVolumes();
        for( StorageVolume volume : volumes ) {
            String state = volume.getState();
            if( !Environment.MEDIA_MOUNTED.equalsIgnoreCase( state ) )
                continue;
            File path_file = getVolumeDirectory( volume );
            if( path_file == null )
                continue;
            String path = path_file.getAbsolutePath();
            String ext = null;
            int[] proto = null;
            if( volume.isRemovable() ) {
                proto = HomeAdapter.EXTERNAL;
                ext = path;
                ext_paths.add( path );
            } else {
                proto = HomeAdapter.LOCAL;
            }
            String title = Utils.isLanguageChanged() ? null : volume.getDescription( ctx );
            CommanderAdapter.Item item = HomeAdapter.makeItem( ctx, proto, title, path, ext );
            ia.add( item );
        }
    }

    @TargetApi(Build.VERSION_CODES.M)
    public static boolean requestPermission( Activity act, String[] perms, int rpc ) {
        ArrayList<String> al = new ArrayList<String>( perms.length ); 
        for( int i = 0; i < perms.length; i++ ) {
            int cp = act.checkPermission( perms[i], android.os.Process.myPid(), android.os.Process.myUid() );
            if( cp != PackageManager.PERMISSION_GRANTED )
                al.add( perms[i] );
        }
        if( al.size() > 0 ) {
            act.requestPermissions( al.toArray(perms), rpc );
            return false;
        }
        return true;
    }

    @TargetApi(Build.VERSION_CODES.M)
    public static Parcelable createIcon( Context ctx, int icon_res_id ) {
        return Icon.createWithResource( ctx, icon_res_id );
    }
    
    @TargetApi(Build.VERSION_CODES.M)
    public static Parcelable createIcon( Bitmap bmp ) {
        return Icon.createWithBitmap( bmp );
    }

    @TargetApi(Build.VERSION_CODES.O)
    public static Bitmap getBitmap( Drawable drawable ) {
        try {
            Drawable d2b = null;
            if( drawable instanceof BitmapDrawable ) {
                return ( (BitmapDrawable)drawable ).getBitmap();
            } else if( drawable instanceof VectorDrawable ) {
                d2b = drawable;
            } else if( drawable instanceof AdaptiveIconDrawable ) {
                Drawable backgroundDr = ( (AdaptiveIconDrawable)drawable ).getBackground();
                Drawable foregroundDr = ( (AdaptiveIconDrawable)drawable ).getForeground();
                Drawable[] drr = new Drawable[2];
                drr[0] = backgroundDr;
                drr[1] = foregroundDr;
                d2b = new LayerDrawable( drr );
            }
            int width  = d2b.getIntrinsicWidth();
            int height = d2b.getIntrinsicHeight();
            Bitmap bitmap = Bitmap.createBitmap( width, height, Bitmap.Config.ARGB_8888 );
            Canvas canvas = new Canvas( bitmap );
            d2b.setBounds( 0, 0, canvas.getWidth(), canvas.getHeight() );
            d2b.draw( canvas );
            return bitmap;
        } catch( Exception e ) {
            Log.e( "getAppIcon()", "", e );
        }
        return null;
    }
    
    @TargetApi(Build.VERSION_CODES.O)
    public static boolean makeShortcut( Context ctx, Intent shortcut_intent, String label, Parcelable icon_p ) {
        try {
            ShortcutManager sm = ctx.getSystemService( ShortcutManager.class );
            if( !sm.isRequestPinShortcutSupported() ) {
                Toast.makeText( ctx, "Your home screen application does not support the Pin Shortcut feature.", Toast.LENGTH_LONG ).show();
                Log.w( "makeShortcut()", "ShortcutManager.isRequestPinShortcutSupported() returned false" );
            }
            Icon icon = (Icon)icon_p;
            ShortcutInfo si = new ShortcutInfo.Builder( ctx, label )
                .setIntent( shortcut_intent )
                .setShortLabel( label )
                .setIcon( icon )
                .build();
            return sm.requestPinShortcut( si, null );
        } catch( Exception e ) {
            Log.e( "GC.ForwardCompat", shortcut_intent.getDataString(), e );
        }
        return false;
    }
}
