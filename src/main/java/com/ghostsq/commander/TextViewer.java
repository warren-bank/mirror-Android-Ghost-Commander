package com.ghostsq.commander;

import com.ghostsq.commander.adapters.CA;
import com.ghostsq.commander.adapters.CommanderAdapter;
import com.ghostsq.commander.utils.Credentials;
import com.ghostsq.commander.utils.ForwardCompat;
import com.ghostsq.commander.utils.TextSearcher;
import com.ghostsq.commander.utils.Utils;

import android.annotation.SuppressLint;
import android.app.ActionBar;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ContentResolver;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.text.Selection;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.method.ScrollingMovementMethod;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewParent;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Toolbar;

import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextViewer extends Activity implements DialogInterface.OnClickListener, TextSearcher.SearchSink {
    public  final static String TAG = "TextViewerActivity";
    private final static String SP_ENC = "encoding";
    public  final static String STRURI = "string:";
    public  final static String STRKEY = "string";
    private ScrollView scrollView;
    public  TextView     textView;
    private ColorsKeeper ck;
    public  Uri uri;
    public  String encoding;
    private boolean ab;
    private Dialog searchDialog;
    private TextSearcher ts;

    @Override
    public void onCreate( Bundle savedInstanceState ) {
        try {
            boolean ct_enabled = false;
            ab = Utils.needActionBar( this );
            SharedPreferences shared_pref = PreferenceManager.getDefaultSharedPreferences( this );
            Utils.setTheme( this, shared_pref.getString( "color_themes", "d" ) );
            ck = new ColorsKeeper( this );
            ck.restore();
            if( ab ) {
                Utils.setActionBar( this, false );
                MenuInflater inflater = getMenuInflater();
                ActionBar actionbar = getActionBar();
                actionbar.setDisplayOptions( ActionBar.DISPLAY_SHOW_CUSTOM );
                actionbar.setCustomView( R.layout.atitle );
                ct_enabled = true;
                setTitle( R.string.textvw_label );
            } else {
                ct_enabled = requestWindowFeature( Window.FEATURE_CUSTOM_TITLE );
            }
            super.setContentView( R.layout.textvw );

            if( !ab && android.os.Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 &&
              !ForwardCompat.hasPermanentMenuKey( this ) ) {
                ImageButton mb = (ImageButton)findViewById( R.id.menu );
                if( mb != null ) {
                    mb.setVisibility( View.VISIBLE );
                    mb.setOnClickListener( new OnClickListener() {
                        @Override
                        public void onClick( View v ) {
                            TextViewer.this.openOptionsMenu();
                        }
                    });
                }
            }
            int fs = Integer.parseInt( shared_pref != null ? shared_pref.getString( "font_size", "12" ) : "12" );
            textView = (TextView)findViewById( R.id.text_view );
            if( textView == null ) {
                Log.e( TAG, "No text view to show the content!" );
                finish();
                return;
            }
            textView.setTextSize( fs );
            textView.setTypeface( Typeface.create( "monospace", Typeface.NORMAL ) );

            textView.setBackgroundColor( ck.bgrColor );
            textView.setTextColor( ck.fgrColor );
//???
            ScrollingMovementMethod smm = new ScrollingMovementMethod();
            textView.setMovementMethod( smm );

            if( ct_enabled ) {
                if( !ab ) {
                    Window w = getWindow();
                    w.setFeatureInt( Window.FEATURE_CUSTOM_TITLE, R.layout.atitle );
                    View at = findViewById( R.id.act_title );
                    if( at != null ) {
                        ViewParent vp = at.getParent();
                        if( vp instanceof FrameLayout ) {
                            FrameLayout flp = (FrameLayout) vp;
                            flp.setBackgroundColor( ck.ttlColor );
                            flp.setPadding( 0, 0, 0, 0 );
                        }
                        at.setBackgroundColor( ck.ttlColor );
                    }
                }
                TextView act_name_tv = (TextView)findViewById( R.id.act_name );
                if( act_name_tv != null )
                    act_name_tv.setText( R.string.textvw_label );
            }
            scrollView = (ScrollView)findViewById( R.id.scroll_view );



            super.onCreate( savedInstanceState );
        }
        catch( Exception e ) {
            Toast.makeText( TextViewer.this, getString( R.string.unkn_err ), Toast.LENGTH_LONG ).show();
            Log.e( TAG, "", e );
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        SharedPreferences prefs = getSharedPreferences( getClass().getSimpleName(), MODE_PRIVATE );
        if( prefs != null )
            encoding = prefs.getString( SP_ENC, "" );
        Intent in = getIntent();
        uri = in.getData();
        if( uri == null || !loadData() ) {
            Log.e( TAG, "No URI " + getIntent().toString() );
            Toast.makeText( TextViewer.this, getString( R.string.nothing_to_open ), Toast.LENGTH_LONG ).show();
            finish();
            return;
        }
        String fn = in.getStringExtra( "filename" );
        if( !Utils.str( fn ) )
            fn = uri.getLastPathSegment();
        if( Utils.str( fn ) ) {
            TextView file_name_tv = (TextView)findViewById( R.id.file_name );
            if( file_name_tv != null ) {
                if( fn.length() > 12 ) {
                    file_name_tv.setTextSize( 32.0f / ( fn.length() + 8 ) + 10 );
                }
                file_name_tv.setText( fn );
            }
            else
                setTitle( fn );
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        SharedPreferences.Editor editor = getSharedPreferences( getClass().getSimpleName(), MODE_PRIVATE ).edit();
        editor.putString( SP_ENC, encoding == null ? "" : encoding );
        editor.commit();
    }
    
    @Override
    protected void onSaveInstanceState( Bundle toSaveState ) {
        Log.i( TAG, "Saving State: " + encoding );
        toSaveState.putString( SP_ENC, encoding == null ? "" : encoding );
        super.onSaveInstanceState( toSaveState );
    }

    @Override
    protected void onRestoreInstanceState( Bundle savedInstanceState ) {
        if( savedInstanceState != null )
            encoding = savedInstanceState.getString( SP_ENC );
        Log.i( TAG, "Restored State " + encoding );
        super.onRestoreInstanceState( savedInstanceState );
    }

    @Override
    public boolean onKeyDown( int keyCode, KeyEvent event ) {
        int c_id = -1;
        char c = (char)event.getUnicodeChar();
        switch( c ) {
        case 'q':
        case '0':
            finish();
            return true;
        case 'g':
            return dispatchCommand( R.id.top );
        case 'G':
            return dispatchCommand( R.id.bot );
        case '/':
            c_id = R.id.search;
            break;
        case 'n':
            c_id = R.id.search_down;
            break;
        case 'p':
            c_id = R.id.search_up;
            break;
        }
        if( c_id != -1 ) {
            final int _c_id = c_id;
            textView.post( new Runnable() {
                @Override
                public void run() {
                    dispatchCommand( _c_id );
                }
            } );
            return true;
        }
        return super.onKeyDown( keyCode, event );
    }
    
    @Override
    public boolean onCreateOptionsMenu( Menu menu ) {
        try {
            Utils.changeLanguage( this );
            MenuInflater inflater = getMenuInflater();
            inflater.inflate( R.menu.text_menu, menu );
            MenuItem mi_sd = menu.findItem( R.id.search_down );
            MenuItem mi_su = menu.findItem( R.id.search_up );
            boolean vis = ts != null;
            mi_sd.setVisible( vis );
            mi_su.setVisible( vis );
            return true;
        } catch( Error e ) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean onPrepareOptionsMenu( Menu menu ) {
        MenuItem mi_en = menu.findItem( R.id.encoding );
        mi_en.setTitle( getString( R.string.encoding ) + " '" + Utils.getEncodingDescr( this, encoding, Utils.ENC_DESC_MODE_BRIEF ) + "'" );
        return super.onPrepareOptionsMenu( menu );
    }

    @Override
    public boolean onMenuItemSelected( int featureId, MenuItem item ) {
        if( dispatchCommand( item.getItemId() ) ) return true; 
        return super.onMenuItemSelected( featureId, item );
    }

    public boolean dispatchCommand( int id ) {
        switch( id ) {
        case R.id.bot:
            scrollView.fullScroll( View.FOCUS_DOWN );
            return true;
        case R.id.top:
            scrollView.fullScroll( View.FOCUS_UP );
            return true;
        case R.id.search:
            showDialog( R.id.search );
            return true;
        case R.id.search_up:
            searchAgain( false );
            return true;
        case R.id.search_down:
            searchAgain( true );
            return true;

        case R.id.encoding: {
                int cen = Integer.parseInt( Utils.getEncodingDescr( this, encoding, Utils.ENC_DESC_MODE_NUMB ) );
                new AlertDialog.Builder( this )
                    .setTitle( R.string.encoding )
                    .setSingleChoiceItems( R.array.encoding, cen, new DialogInterface.OnClickListener() {
                        public void onClick( DialogInterface dialog, int i ) {
                            encoding = getResources().getStringArray( R.array.encoding_vals )[i];
                            Log.i( TAG, "Chosen encoding: " + encoding );
                            dialog.dismiss();
                            loadData();
                        }
                    }).show();
            }
            return true;
            /*
        case WRAP: 
            try {
                EditText te = (EditText)findViewById( R.id.editor );
                horScroll = horScroll ? false : true;
                te.setHorizontallyScrolling( horScroll ); 
            }
            catch( Exception e ) {
                System.err.println("Exception: " + e );
            } 
            */
        case R.id.exit:
            finish();
            break;
        }
        return false;
    }

    private class DataLoadTask extends AsyncTask<Void, String, CharSequence> {
        @Override
        protected CharSequence doInBackground( Void... v ) {
            Uri uri = TextViewer.this.uri;
            try {
                final String   scheme = uri.getScheme();
                CommanderAdapter ca = null;
                InputStream is = null;
                if( ContentResolver.SCHEME_CONTENT.equals( scheme ) ) {
                    is = getContentResolver().openInputStream( uri ); 
                } else {
                    ca = CA.CreateAdapterInstance( uri, TextViewer.this );
                    if( ca != null ) {
                        Credentials crd = null; 
                        try {
                            crd = (Credentials)TextViewer.this.getIntent().getParcelableExtra( Credentials.KEY );
                        } catch( Exception e ) {
                            Log.e( TAG, "on taking credentials from parcel", e );
                        }
                        ca.setCredentials( crd );
                        is = ca.getContent( uri );
                    }
                }
                if( is != null ) {
                    CharSequence cs = Utils.readStreamToBuffer( is, encoding );
                    if( ca != null ) { 
                        ca.closeStream( is );
                        ca.prepareToDestroy();
                    }
                    else
                        is.close();
                    return cs;
                }
                publishProgress( getString( R.string.cant_open ) );
            } catch( OutOfMemoryError e ) {
                Log.e( TAG, uri.toString(), e );
                publishProgress( getString( R.string.too_big_file, uri.getPath() ) );
            } catch( Throwable e ) {
                Log.e( TAG, uri.toString(), e );
                publishProgress( getString( R.string.failed ) + e.getLocalizedMessage() );
            }
            return null;
        }
        @Override
        protected void onProgressUpdate( String... err ) {
            Toast.makeText( TextViewer.this, err[0], Toast.LENGTH_LONG ).show();
        }

        @Override
        protected void onPostExecute( CharSequence cs ) {
            try {
                if( cs == null ) {
                    Log.e( TAG, "Nothing loaded!" );
                    return;
                }
                Log.d( TAG, "Loaded charactes: " + cs.length() );
                if( TextViewer.this.textView != null )
                    TextViewer.this.textView.setText( cs );
            } catch( Throwable e ) {
                onProgressUpdate( getString( R.string.failed ) + e.getLocalizedMessage() );
                e.printStackTrace();
            }
        }
     }
     
     private final boolean loadData() {
        if( uri != null ) { 
            try {
                final String   scheme = uri.getScheme();
                if( STRKEY.equals( scheme ) ) {
                    Intent i = getIntent();
                    String str = i.getStringExtra( STRKEY );
                    if( str != null ) {
                        textView.setText( str );
                        return true;
                    }
                    return false;
                }
                new DataLoadTask().execute();
                return true;
            } catch( OutOfMemoryError e ) {
                Log.e( TAG, uri.toString(), e );
                Toast.makeText(this, getString( R.string.too_big_file, uri.getPath() ), Toast.LENGTH_LONG).show();
            } catch( Throwable e ) {
                Log.e( TAG, uri.toString(), e );
                Toast.makeText(this, getString( R.string.failed ) + e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
            }
        }
        return false;
    }

    @Override
    protected Dialog onCreateDialog( int id ) {
        if( searchDialog != null )
            return searchDialog;
        LayoutInflater factory = LayoutInflater.from( this );
        View view = factory.inflate( R.layout.text_search, null );
        AlertDialog ad = new AlertDialog.Builder( this )
                .setView( view )
                .setTitle( R.string.search_title )
                .setPositiveButton( R.string.dialog_ok, this )
                .setNegativeButton( R.string.dialog_cancel, this )
                .create();
        ad.getWindow().setSoftInputMode( WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE );
        return ad;
    }

    @Override
    protected void onPrepareDialog( int id, Dialog d ) {
        super.onPrepareDialog( id, d );
        EditText pattern = d.findViewById( R.id.pattern );
        CheckBox regex   = d.findViewById( R.id.regex );
        CheckBox cases   = d.findViewById( R.id.case_sensitive );
        CheckBox words   = d.findViewById( R.id.whole_words );
        CheckBox backw   = d.findViewById( R.id.backwards );
        SharedPreferences prefs = getSharedPreferences( getClass().getSimpleName(), MODE_PRIVATE );
        pattern.setText(  prefs.getString( "pattern", "" ) );
        regex.setChecked( prefs.getBoolean( "regex", false ) );
        cases.setChecked( prefs.getBoolean( "cases", false ) );
        words.setChecked( prefs.getBoolean( "words", false ) );
        backw.setChecked( prefs.getBoolean( "backw", false ) );
        pattern.setSelection( 0, pattern.getText().length() );
    }

    // --- DialogInterface.OnClickListener implementation ---

    @Override
    public void onClick( DialogInterface di, int which ) {
        if( which != DialogInterface.BUTTON_POSITIVE ) {
            di.cancel();
            return;
        }
        Dialog d = (Dialog)di;
        String  finds = ((EditText)d.findViewById( R.id.pattern )).getText().toString();
        boolean regex = ((CheckBox)d.findViewById( R.id.regex )).isChecked();
        boolean backw = ((CheckBox)d.findViewById( R.id.backwards )).isChecked();
        boolean cases = ((CheckBox)d.findViewById( R.id.case_sensitive )).isChecked();
        boolean words = ((CheckBox)d.findViewById( R.id.whole_words )).isChecked();
        SharedPreferences.Editor editor = getSharedPreferences( getClass().getSimpleName(), MODE_PRIVATE ).edit();
        editor.putString( "pattern", finds );
        editor.putBoolean( "regex", regex );
        editor.putBoolean( "cases", cases );
        editor.putBoolean( "words", words );
        editor.putBoolean( "backw", backw );
        editor.commit();
        startSearch( finds, !cases, regex, words, !backw );
    }

    private boolean startSearch( String search_for, boolean ignore_case, boolean regex, boolean words, boolean down ) {
        if( ts == null ) ts = new TextSearcher( this );
        CharSequence cs = textView.getText();
        if( !(cs instanceof Spannable ) ) return false;
        ts.setTextToSearchIn( cs );
        if( regex )
            ts.setSearchRegEx( search_for, ignore_case, words );
        else
            ts.setSearchString( search_for, ignore_case, words );
        boolean found = ts.search( false, down );
        if( !found )
            Toast.makeText( TextViewer.this, getString( R.string.not_found ), Toast.LENGTH_SHORT ).show();
        invalidateOptionsMenu();
        return found;
    }

    private boolean searchAgain( boolean down ) {
        if( ts == null ) {
            showDialog( R.id.search );
            return false;
        }
        boolean found = ts.search( true, down );
        if( !found ) {
            Toast.makeText( TextViewer.this, getString( R.string.not_found ), Toast.LENGTH_SHORT ).show();
        }
        return found;
    }

    // --- TextSearcher.SearchSink implementation ---

    @Override
    public void found( int beg, int end ) {
        Log.d( TAG, "found: " + beg + "-" + end );
        CharSequence cs = textView.getText();
        if( !(cs instanceof Spannable ) ) {
            Log.e( TAG, "Text is not spannable!" );
            return;
        }
        Spannable sp = (Spannable)cs;
        BackgroundColorSpan[] bspans = sp.getSpans( 0, sp.length(), BackgroundColorSpan.class );
        for( BackgroundColorSpan bcs : bspans )
            sp.removeSpan( bcs );
        ForegroundColorSpan[] fspans = sp.getSpans( 0, sp.length(), ForegroundColorSpan.class );
        for( ForegroundColorSpan fcs : fspans )
            sp.removeSpan( fcs );
        sp.setSpan( new BackgroundColorSpan( ck.selColor ), beg, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE );
        sp.setSpan( new ForegroundColorSpan( ck.sfgColor ), beg, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE );
        int line = textView.getLayout().getLineForOffset( beg );
        int y = (int)((line + 0.5) * textView.getLineHeight ());
        y -= scrollView.getHeight() / 2;
        scrollView.smoothScrollTo(0, y );
/*

        Spannable ss = new SpannableString( cs );
        ss.setSpan( new BackgroundColorSpan(0xFF8B008B), beg, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE );


*/
//        Selection.setSelection( sp, beg, end );
        textView.requestFocus();
    }
}
