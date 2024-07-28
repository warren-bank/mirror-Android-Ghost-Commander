package com.ghostsq.commander.toolbuttons;

import android.content.Context;
import android.content.SharedPreferences;

import com.ghostsq.commander.R;
import com.ghostsq.commander.Tools;

import java.util.ArrayList;

public class ToolButtons extends ArrayList<ToolButton> 
{
    private static final long serialVersionUID = 1L;
    private static final String pref_key = "tool_buttons"; 
    public final String TAG = getClass().getName();
    
    public final void restore( SharedPreferences shared_pref, Context context, boolean ab ) {
        String bcns = shared_pref.getString( pref_key, null );
        if( bcns != null && bcns.length() > 0 ) {
            // add new introduced buttons here like below:
            if( !bcns.contains( "search" ) ) bcns += ",search";
            if( !bcns.contains( "menu"   ) ) bcns += ",menu";
            if( !bcns.contains( "totop"  ) ) bcns += ",totop";
            if( !bcns.contains( "tobot"  ) ) bcns += ",tobot";
            if( !bcns.contains( "go_up"  ) ) bcns += ",go_up";
            if( !bcns.contains( "swap"   ) ) bcns += ",swap";
            if( !bcns.contains( "compare") ) bcns += ",compare";
            if( !bcns.contains( "filter" ) ) bcns += ",filter";
            if( !bcns.contains( "dirsz"  ) ) bcns += ",dirsz";

            String[] bcna = bcns.split( "," );
            for( String bcn : bcna ) {
                int bi = Tools.getId( bcn );
                if( bi == 0 ) continue;
                ToolButton tb = new ToolButton( bi );
                tb.restore( shared_pref, context );
                add( tb );
            }
        }
        else {
            int[] bia = Tools.getIds();
            for( int bi : bia ) {
                if( Tools.getCodeName( bi ) == null ) continue;
                ToolButton tb = new ToolButton( bi );
                if( ab ) {
                    switch( bi ) {
                     case R.id.by_name: 
                     case R.id.by_ext:  
                     case R.id.by_size: 
                     case R.id.by_date: 
                     case R.id.home:    
                     case R.id.action_back:
                     case R.id.sel_all:
                     case R.id.uns_all: 
                     case R.id.menu: 
                     case R.id.filter:
                     case R.id.search:
                     case R.id.compare:
                     case R.id.favs:
                     case R.id.hidden:
                        tb.setVisible( false );
                        break;
                    }
                }
                tb.restore( shared_pref, context );
                add( tb );
            }
        }
    }
    public final void store( SharedPreferences.Editor editor ) {
        StringBuilder bicsb = new StringBuilder();
        for( int i = 0; i < size(); i++ ) {
            ToolButton tb = get( i );
            if( i > 0 ) bicsb.append( "," );
            bicsb.append( tb.getCodeName() );
            tb.store( editor );
        }
        editor.putString( pref_key, bicsb.toString() );
    }
}
