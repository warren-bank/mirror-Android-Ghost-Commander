package com.ghostsq.commander.adapters;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.regex.Pattern;

import com.ghostsq.commander.ColorsKeeper;
import com.ghostsq.commander.Commander;
import com.ghostsq.commander.FileCommander;
import com.ghostsq.commander.R;
import com.ghostsq.commander.root.RootAdapter;
import com.ghostsq.commander.utils.ForwardCompat;
import com.ghostsq.commander.utils.Utils;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManager.NameNotFoundException;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.hardware.usb.UsbConstants;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.util.Log;
import android.util.SparseBooleanArray;
import android.view.ContextMenu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;

public class HomeAdapter extends CommanderAdapterBase {
    private final static String TAG = "HomeAdapter";
    public static final String DEFAULT_LOC = "home:";
    private final static int FORGET_CMD = 4945, PREFS_CMD = 4342, OPEN_SAF = 9036;
    private boolean root = false;
    private static final int[] FAVS     = { R.string.favs,    R.string.favs_descr,    R.drawable.favs    };
    public  static final int[] LOCAL    = { R.string.local,   R.string.local_descr,   R.drawable.fs      };
    private static final int[] TEMP     = { R.string.temp,    R.string.temp_descr,    R.drawable.fs      };
    public  static final int[] EXTERNAL = { R.string.external,R.string.external_descr,R.drawable.usd     };
    private static final int[] MEDIA    = { R.string.media,   R.string.media_descr,   R.drawable.ms      };
    private static final int[] SAF      = { R.string.saf  ,   R.string.saf_descr,     R.drawable.saf     };
    private static final int[] FTP      = { R.string.ftp,     R.string.ftp_descr,     R.drawable.ftp     };
    private static final int[] PLUGINS  = { R.string.plugins, R.string.plugins_descr, R.drawable.plugins };
    private static final int[] ROOT     = { R.string.root,    R.string.root_descr,    R.drawable.root    };
    private static final int[] MOUNT    = { R.string.mount,   R.string.mount_descr,   R.drawable.mount   };
    private static final int[] APPS     = { R.string.apps,    R.string.apps_descr,    R.drawable.android };
    private static final int[] EXIT     = { R.string.exit,    R.string.exit_descr,    R.drawable.exit    };
    
    private Item[] items = null;

    private Item makeItem( int[] mode, String scheme ) {
        return HomeAdapter.makeItem( ctx, mode, null, scheme, null );
    }

    private Item makeItem( int[] mode, String scheme, String ext ) {
        return HomeAdapter.makeItem( ctx, mode, null, scheme, ext );
    }

    public static Item makeItem( Context ctx, int[] mode, String title, String scheme, String ext ) {
        Item item = new Item();
//PP
        item.name = Utils.str(title) ? title : ctx.getString( mode[0] );
        if( Utils.str(ext) )
            item.name += ": " + ext;
        item.attr = ctx.getString( mode[1] );
        item.icon_id = mode[2];
        item.origin = scheme;
        return item;
    }
    
    public HomeAdapter( Context ctx_ ) {
        super( ctx_, DETAILED_MODE | NARROW_MODE | SHOW_ATTR | ATTR_ONLY );
        setCount( getNumItems() );
    }

    @Override
    public String getScheme() {
        return "home";
    }

    @Override
    public int setMode( int mask, int val ) {
        if( ( mask & ( MODE_WIDTH | MODE_DETAILS | MODE_ATTR ) ) == 0 )
            super.setMode( mask, val );
        mode &= ~ICON_TINY;
        if( ( mask & MODE_ROOT ) != 0 ) {
            root = ( mode & MODE_ROOT ) != 0;
            setCount( getNumItems() );
            notifyDataSetChanged();
        }
        return mode;
    }    
    
    @Override
    public boolean hasFeature( Feature feature ) {
        switch( feature ) {
        case MOUNT:
            return true;
        case HOME:
        case SORTING:
            return false;
        default: return super.hasFeature( feature );
        }
    }
    
    @Override
    public String toString() {
        return "home:";
    }
    /*
     * CommanderAdapter implementation
     */
    @Override
    public Uri getUri() {
        return Uri.parse( toString() );
    }
    @Override
    public void setUri( Uri uri ) {
    }
    
    @Override
    public boolean readSource( Uri tmp_uri, String pbod ) {
        try {
            String[] dirs = null;
            items = null;
            ArrayList<Item> ia = new ArrayList<Item>();
            Utils.changeLanguage( ctx );

            ia.add( makeItem( FAVS, "favs" ) );
            if( android.os.Build.VERSION.SDK_INT >= Build.VERSION_CODES.N ) {
                ArrayList<String> ext_paths = new ArrayList<String>();
                ForwardCompat.getVolumeItems( ctx, ia, ext_paths );
                if( ext_paths.size() > 0 ) {
                    dirs = new String[ext_paths.size()];
                    ext_paths.toArray( dirs );
                }
            } else {
                if( Environment.getExternalStorageDirectory().canRead() )
                    ia.add( makeItem( LOCAL, "fs" ) );
                else {
                    File temp_dir = Utils.getTempDir( ctx );
                    ia.add( makeItem( TEMP, temp_dir.getAbsolutePath(), null ) );
                }
                String fs = Environment.getExternalStorageDirectory().getAbsolutePath();
                fs = Utils.mbAddSl( fs );
                dirs = getStorageDirs( ctx );
                if( dirs != null ) {
                    for( int i = 0; i < dirs.length; i++ ) {
                        String path = dirs[i];
                        if( !Utils.str( path ) || fs.equals( path ) ) continue;
                        File dir_file = new File( path );
                        if( !dir_file.canRead() ) continue;
                        Item item = makeItem( EXTERNAL, path, path );
                        ia.add( item );
                    }
                }
            }
            if( android.os.Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP ) {
                Item item = makeItem( SAF, SAFAdapter.ORG_SCHEME );
                item.dir = true;
                ia.add( item );
                if( android.os.Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q ) {
                    String fs = Environment.getExternalStorageDirectory().getAbsolutePath();
                    fs = Utils.mbAddSl( fs );
                    if( dirs != null ) {
                        for( int i = 0; i < dirs.length; i++ ) {
                            String path = dirs[i];
                            if( !Utils.str( path ) || fs.equals( path ) ) continue;
                            String simple_uri = SAFAdapter.getUserFriendlyURI( path );
                            item = makeItem( SAF, simple_uri, path );
                            item.dir = true;
                            item.attr = s( SAFAdapter.loadURI( ctx, simple_uri ) == null ? R.string.saf_pick : R.string.saf_picked );
                            ia.add( item );
                        }
                    }
                }
            }
            
            ia.add( makeItem( FTP, "ftp" ) );
            
            Utils.changeLanguage( ctx );            
            final String package_prefix = "com.ghostsq.commander";
            final String this_package = ctx.getPackageName();
            final int sfx_pos = package_prefix.length() + 1;
            PackageManager  pm = ctx.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo( this_package, 0 );
            String[]    ghosts = pm.getPackagesForUid( ai.uid );
            if( ghosts != null &&  ghosts.length > 1 ) {
                Arrays.sort( ghosts, new Comparator<String>() {
                    public int compare( String i1, String i2 ) {
                        if( i1.indexOf( "sftp"  ) > 0 ) return -1;
                        if( i1.indexOf( "samba" ) > 0 ) return i2.indexOf( "sftp" ) > 0 ? 1 : -1;
                        return 0;
                    }
                } );
                
                for( String pkgn : ghosts ) {
                    if( this_package.equals( pkgn ) ) continue;
                    ApplicationInfo pai = null;
                    Resources pre = null;
                    try {
                        pai = pm.getApplicationInfo( pkgn, 0 );
                        if( pai == null ) continue;
                        pre = pm.getResourcesForApplication( pai );
                        if( pre == null ) continue;
                    } catch( Exception e ) { 
                        continue; //  v4.4
                    }
                    Log.d( TAG, pkgn );
                    if( sfx_pos > pkgn.length() )
                        continue;
                    String pkg_sfx = pkgn.substring( sfx_pos );
                    if( "donate".equals( pkg_sfx ) )
                        continue;
                    Item item = new Item();
                    ia.add( item );
                    if( "samba".equals( pkg_sfx ) ||  "smb".equals( pkg_sfx ) ) {
                        item.name = s( R.string.smb );
                        item.attr = s( R.string.smb_descr );
                        item.icon_id = R.drawable.smb;
                        item.dir = "smb".equals( pkg_sfx );
                    } else
                    if( "sftp".equals( pkg_sfx ) ) {
                        item.name = s( R.string.sftp );
                        item.attr = s( R.string.sftp_descr );
                        item.icon_id = R.drawable.sftp;
                        item.dir = true;
                    } else {                        
                        Utils.changeLanguage( ctx, pre );
                        if( pai.descriptionRes != 0 ) {
                            String descr = pre.getString( pai.descriptionRes );
                            if( Utils.str( descr ) ) {
                                int cp = descr.indexOf( ':' );
                                if( cp > 0 ) {
                                    item.name = descr.substring( 0, cp ); 
                                    item.attr = descr.substring( cp+1 ); 
                                }
                            }
                        }
                        if( !Utils.str( item.name ) )
                            item.name = pre.getString( pai.labelRes );
                        Drawable logo = getLogo( pm, pai );
                        item.setIcon( logo != null ?  logo  :  pm.getApplicationIcon( pai ) );
                        item.dir = true;    // to be used in the "forget" feature
                    }
                    item.origin = pkg_sfx;
                }
            }
//            ia.add( makeItem( PLUGINS, "pl" ) );  // ?how to show only plugins, not other apps???
            if( root ) {
                ia.add( makeItem( ROOT, "root" ) );
                ia.add( makeItem( MOUNT, "mount" ) );
                ia.add( makeItem( MEDIA, MSAdapter.SCHEME ) );
            }
            ia.add( makeItem( APPS, "apps" ) );
            ia.add( makeItem( EXIT, "exit" ) );
            
            items = new Item[ia.size()];
            ia.toArray( items );
            
            setCount( getNumItems() );
        } catch( NameNotFoundException e ) {
            e.printStackTrace();
        } 
        notify( pbod );
        return true;
    }

    public static Drawable getLogo( PackageManager pm, ApplicationInfo pai ) {
        return pai.logo == 0 ? null : pm.getApplicationLogo( pai );
    }
    
    @Override
    public void reqItemsSize( SparseBooleanArray cis ) {
        notErr();
    }
    @Override
    public boolean copyItems( SparseBooleanArray cis, CommanderAdapter to, boolean move ) {
        return notErr();
    }
        
    @Override
    public boolean createFile( String fileURI ) {
        return notErr();
    }

    @Override
    public void createFolder( String new_name ) {
        notErr();
    }

    @Override
    public boolean deleteItems( SparseBooleanArray cis ) {
        return notErr();
    }
    
    @Override
    public void openItem( int position ) {
        Item item = (Item)getItem( position );
        if( item.origin == null )
            return;

        String uri_s = null;
        if( "ftp".equals( item.origin ) ) { 
            commander.dispatchCommand( FileCommander.FTP_ACT ); 
            return; 
        }
        if( "sftp".equals( item.origin ) ) { 
            commander.dispatchCommand( FileCommander.SFTP_ACT ); 
            return; 
        }
        if( "samba".equals( item.origin ) || "smb".equals( item.origin ) ) {
            commander.dispatchCommand( FileCommander.SMB_ACT ); 
            return; 
        }
        if( "pl".equals( item.origin ) ) {
            Intent i = new Intent( Intent.ACTION_VIEW );
            i.setData( Uri.parse( s( R.string.plugins_uri ) ) );
            commander.issue( i, 0 );
            return; 
        }
        if( "exit".equals( item.origin ) ) { 
            commander.dispatchCommand( R.id.exit ); 
            return; 
        }
        if( item.origin.toString().startsWith( SAFAdapter.ORG_SCHEME ) ) {
            uri_s = SAFAdapter.loadURI( ctx, item.origin.toString() );
            if( uri_s == null ) {
                SAFAdapter.picking_generic = SAFAdapter.ORG_SCHEME.equals( item.origin );
                commander.issue( SAFAdapter.getDocTreeIntent(), Commander.REQUEST_OPEN_DOCUMENT_TREE );
                return;
            }
        } else if( "fs".equals( item.origin ) ) 
            uri_s = Environment.getExternalStorageDirectory().getAbsolutePath(); 
        else {
            String scheme = (String)item.origin;
            if( scheme.indexOf( '/' ) >= 0 )
                uri_s = scheme;
            else
                uri_s = item.origin + ":";
        }
        if( Utils.str( uri_s ) )
            commander.Navigate( Uri.parse( uri_s ), null, null );
    }

    @Override
    public boolean receiveItems( String[] full_names, int move_mode ) {
        return notErr();
    }
    
    @Override
    public boolean renameItem( int position, String newName, boolean c ) {
        return notErr();
    }

    private int getNumItems() {
        return items == null ? 0 : items.length;
    }
   
    @Override
    public String getItemName( int position, boolean full ) {
        return items == null || position >= items.length ? "" : items[position].name;
    }
    
    /*
     * BaseAdapter implementation
     */
    @Override
    public Object getItem( int position ) {
        return items[position];
    }
    @Override
    public View getView( int position, View convertView, ViewGroup parent ) {
        Item item = (Item)getItem( position );
        if( item == null ) return null;
        return getView( convertView, parent, item );
    }

    @Override
    public void populateContextMenu( ContextMenu menu, AdapterView.AdapterContextMenuInfo acmi, int num ) {
        Item item = (Item)getItem( acmi.position );
        if( item == null  ) return;
        String schema = item.origin instanceof String ? (String)item.origin : null;
        if( !Utils.str( schema ) ) return;
        if( schema.startsWith( MSAdapter.SCHEME ) ) {
                 MSAdapter.populateHomeContextMenu( ctx, menu );
            ContentAdapter.populateHomeContextMenu( ctx, menu );
            return;
        }
        if( SAFAdapter.ORG_SCHEME.startsWith( schema ) ) {
            menu.add( 0, OPEN_SAF,   0, R.string.open_as );
            menu.add( 0, FORGET_CMD, 0, R.string.forget );
            return;
        }
        if( item.dir ) {
            File plugin_prefs_f = getPluginPrefsFile( (String)item.origin ); 
            if( plugin_prefs_f.exists() )
                menu.add( 0, FORGET_CMD, 0, R.string.forget );
            Intent intent = getPluginPrefIntent( (String)item.origin );
            PackageManager packageManager = ctx.getPackageManager();
            List<ResolveInfo> list = packageManager.queryIntentActivities( intent, PackageManager.MATCH_DEFAULT_ONLY );
            if( list.size() > 0 )
                menu.add( 0, PREFS_CMD, 0, R.string.prefs );
            return;
        }
        if( RootAdapter.DEFAULT_LOC.startsWith( schema ) )
            RootAdapter.populateHomeContextMenu( ctx, menu );
    }

    private final File getPluginPrefsFile( String schema ) {
        File shared_prefs_f = new File( ctx.getFilesDir().getParentFile(), "shared_prefs" );
        File plugin_prefs_f = new File( shared_prefs_f, schema + ".xml" );
        return plugin_prefs_f;
    }
    
    private final Intent getPluginPrefIntent( String plugin_name ) {
        String package_n = "com.ghostsq.commander." + plugin_name;
        String class_n    = package_n + ".Prefs";
        Intent intent = new Intent();
        intent.setComponent( new ComponentName( package_n, class_n ) );
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences( ctx );
        intent.putExtra( "theme", ColorsKeeper.getTheme( ctx ) );
        intent.putExtra( "language", sp.getString( "language", "" ) );
        return intent;
    }        
   
    @Override
    public void doIt( int command_id, SparseBooleanArray cis ) {
        try {
            Item item = bitsToItem( cis );
            if( item == null  ) return;
            String schema = item.origin instanceof String ? (String)item.origin : null;
            if( !Utils.str( schema ) ) return;
            if( schema.startsWith( MSAdapter.SCHEME ) ) {
                String fragment = MSAdapter.getFragment( command_id );
                if( fragment != null ) {
                    commander.Navigate( Uri.parse( schema + "#" + fragment ), null, null );
                    return;
                }
                Uri content_uri = ContentAdapter.getBaseUri( command_id );
                if( content_uri != null ) {
                    commander.Navigate( content_uri, null, null );
                    return;
                }
            }
            if( item.dir ) {
                if( FORGET_CMD == command_id ) {
                    if( SAFAdapter.ORG_SCHEME.equals( item.origin ) ) {
                        SAFAdapter.saveURI( ctx, null );
                        //commander.dispatchCommand( R.id.exit );
                        return;
                    }
                    File plugin_prefs_f = getPluginPrefsFile( schema );
                    if( plugin_prefs_f.exists() ) {
                        plugin_prefs_f.delete();
                        commander.dispatchCommand( R.id.exit );
                    }
                    return;
                }
                if( PREFS_CMD == command_id ) {
                    Intent intent = getPluginPrefIntent( schema );
                    Log.d( TAG, "Starting Activity" );
                    commander.issue( intent, 0 );
                    return;
                }
            }
            if( RootAdapter.DEFAULT_LOC.startsWith( schema ) ) {
                RootAdapter ra = new RootAdapter( ctx );
                ra.Init( commander );
                ra.doIt( command_id, cis );
            }
            if( SAFAdapter.ORG_SCHEME.startsWith( schema ) && OPEN_SAF == command_id ) {
                commander.issue( SAFAdapter.getDocTreeIntent(), Commander.REQUEST_OPEN_DOCUMENT_TREE );
                return;
            }
        } catch( Exception e ) {
            Log.e( TAG, "" + command_id, e );
        }
    }

    private final Item bitsToItem( SparseBooleanArray cis ) {
        try {
            for( int i = 0; i < cis.size(); i++ )
                if( cis.valueAt( i ) )
                    return items[ cis.keyAt( i ) ];
        } catch( Exception e ) {
            Log.e( TAG, "", e );
        }
        return null;
    }

    private static String[] getStorageDirs( Context ctx ) {
        List<String> sdal = new ArrayList<>();
        File[] ff = ctx.getExternalFilesDirs( "external" );
        if( ff != null ) {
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
                sdal.add( path.substring( 0, pos ) );
            }
        }
        File parent = new File( "/storage" );
        try {
            File[] subs = parent.listFiles();
            for( File f : subs ) {
                try {
                    if( f.exists() && f.getName().toLowerCase().contains( "usb" ) && f.canExecute() )
                        sdal.add( f.getAbsolutePath() );
                } catch( Exception e ) {
                    Log.e( TAG, f.getName(), e );
                }
            }
        } catch( Exception e ) {
            Log.e( TAG, "", e );
        }
        String[] res = new String[sdal.size()];
        sdal.toArray( res );
        return res;
    }
}
