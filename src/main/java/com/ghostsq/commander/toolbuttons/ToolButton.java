package com.ghostsq.commander.toolbuttons;

//import com.ghostsq.toolbuttons.R;

import com.ghostsq.commander.R;
import com.ghostsq.commander.Tools;
import com.ghostsq.commander.adapters.CA;
import com.ghostsq.commander.adapters.CommanderAdapter.Feature;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.util.Log;

public class ToolButton {
    private final static String TAG = "ToolButton";
    private int id;
    private int def_caption_r_id;
    private String codename;
    private String caption;
    private boolean visible;
    private boolean modified;

    ToolButton( int id_ ) {
        id = id_;
        codename = Tools.getCodeName( id_ );
        def_caption_r_id = Tools.getCaptionRId( id_ );
        caption = null;
        modified = false;
        visible = Tools.getVisibleDefault( id_ );
    }
    public final int getId() {
        return id;
    }
    final String getName( Context c ) {
        int id = def_caption_r_id;
        switch( def_caption_r_id ) {
        case R.string.F8:   id = R.string.delete_title; break;
        case R.string.F9:   id = R.string.prefs_label;  break;
        case R.string.sz:   id = R.string.info;         break;
        }
        return c.getString( id );
    }
    private final String getVisiblePropertyName() {
        return "show_" + codename; 
    }
    private final String getCaptionPropertyName() {
        return "caption_" + codename; 
    }
    public final void restore( SharedPreferences shared_pref, Context context ) {
        try {
            visible = shared_pref.getBoolean( getVisiblePropertyName(), visible );
            caption = shared_pref.getString( getCaptionPropertyName(), context.getString( def_caption_r_id ) );
        } catch( Exception e ) {
            Log.d( TAG, codename, e );
        }
    }
    public final void store( SharedPreferences.Editor editor ) {
        editor.putBoolean( getVisiblePropertyName(), visible );
        if( modified )
            editor.putString( getCaptionPropertyName(), caption );
    }
    
    public final String getCaption() {
        return caption;
    }
    final void setCaption( String caption_ ) {
        if( !caption.equals( caption_ ) ) {
            modified = true;
            caption = caption_;
        }
    }
    public final boolean isVisible() {
        return visible;
    }
    public final void setVisible( boolean v ) {
        visible = v;
    }
    public final String getCodeName() {
        return codename;
    }
    public final char getBoundKey() {
        return Tools.getBoundKey( id );
    }
}
