package com.ghostsq.commander;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.support.test.InstrumentationRegistry;
import android.support.test.runner.AndroidJUnit4;
import android.text.Html;
import android.util.Log;
import android.widget.Toast;

import com.ghostsq.commander.adapters.CA;
import com.ghostsq.commander.adapters.CommanderAdapter;
import com.ghostsq.commander.adapters.Engine;
import com.ghostsq.commander.utils.Credentials;
import com.ghostsq.commander.utils.Utils;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/**
 * Instrumented test, which will execute on an Android device.
 *
 * @see <a href="http://d.android.com/tools/testing">Testing documentation</a>
 */
@RunWith(AndroidJUnit4.class)
public class InstrumentedTest implements Commander {
    CommanderAdapter ca;

    @Test
    public void useAppContext() {
        assertEquals( "com.ghostsq.commander", getContext().getPackageName() );
        //testFSAdapter();
        testFTPAdapter();
    }

    public void testFSAdapter() {
        Uri u = Uri.parse( "/sdcard" );
        ca = CA.CreateAdapterInstance( u, getContext() );
        assertNotNull( "Adapter is null!", ca );
        ca.Init( this );
        ca.setUri( u );
        //assertEquals( "set/get URIs do not match!", u, ca.getUri() );
        ca.readSource( u, null );
    }

    public void testFTPAdapter() {
        Uri u = Uri.parse( "ftp://speedtest.tele2.net/" );
        ca = CA.CreateAdapterInstance( u, getContext() );
        assertNotNull( "Adapter is null!", ca );
        ca.Init( this );
        ca.setUri( u );
        //assertEquals( "set/get URIs do not match!", u, ca.getUri() );
        ca.readSource( u, null );
    }


    @Override
    public Context getContext() {
        return InstrumentationRegistry.getTargetContext();
    }
    @Override
    public void issue( Intent in, int ret ) {
    }
    @Override
    public void showError( String msg ) {
    }
    @Override
    public void showInfo( String msg ) {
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
        assertTrue( "Operation has failed!", m.what == OPERATION_COMPLETED );
        assertNotNull( "Adapter is null!", ca );
        assertNotNull( "Adapter does not return an item!", ca.getItemUri( 1 ) );
        return false;
    }
    @Override
    public boolean startEngine( Engine e ) {
        e.setHandler( new Handler() {
            @Override
            public void handleMessage( Message msg ) {
                InstrumentedTest.this.notifyMe( msg );
            }
        });
        e.start();
        return true;
    }


}
