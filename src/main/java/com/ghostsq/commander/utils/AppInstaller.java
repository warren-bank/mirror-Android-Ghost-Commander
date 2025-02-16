package com.ghostsq.commander.utils;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class AppInstaller {
    private final static String TAG = "AppsInstaller";
    private final Context ctx;
    private PackageInstaller packageInstaller;

    public AppInstaller( Context ctx ) {
        this.ctx = ctx;
        packageInstaller = ctx.getPackageManager().getPackageInstaller();
    }

    public boolean installApk( File[] files ) {
        if( files == null ) return false;
        long totalSize = 0;
        int  sessionId = 0;

        for( File f : files ) {
            Log.d( TAG, "to install: " + f.getName() );
            totalSize += f.length();
        }

        final PackageInstaller.SessionParams sessionParams = new PackageInstaller.SessionParams( PackageInstaller.SessionParams.MODE_FULL_INSTALL );
        sessionParams.setSize( totalSize );

        try {
            sessionId = packageInstaller.createSession( sessionParams );
            boolean ok = true;
            for( File f : files ) {
                ok = sessionWrite( sessionId, f ) && ok;
            }
            if( sessionCommit( sessionId ) )
                return true;
            else
                Log.e( TAG, "Fails!" );
        } catch( Exception e ) {
            Log.e( TAG, "", e );
        }
        return false;
    }

    private boolean sessionWrite( int sessionId, File file ) {
        PackageInstaller.Session session = null;
        InputStream in = null;
        OutputStream out = null;
        try {
            session = packageInstaller.openSession( sessionId );
            in = new FileInputStream( file );
            out = session.openWrite( file.getName(), 0, file.length() );

            int total = 0;
            byte[] buffer = new byte[65536];
            int c;
            while( ( c = in.read( buffer ) ) != -1 ) {
                total += c;
                out.write( buffer, 0, c );
            }
            session.fsync( out );
            Log.d( TAG, "Success: streamed " + total + " bytes" );
            return true;
        } catch( IOException e ) {
            Log.e( TAG, "Error: failed to write; " + e.getMessage() );
            return false;
        } finally {
            try {
                out.close();
                in.close();
                session.close();
            } catch( Exception e ) {
                Log.e( TAG, "", e );
            }
        }
    }

    private boolean sessionCommit( int sessionId ) {
        try( PackageInstaller.Session session = packageInstaller.openSession( sessionId ))  {
            Intent callbackIntent = new Intent( ctx.getApplicationContext(), APKInstallCallback.class );
            PendingIntent pendingIntent;
            pendingIntent = PendingIntent.getService( ctx.getApplicationContext(), 0, callbackIntent, PendingIntent.FLAG_MUTABLE );
            session.commit( pendingIntent.getIntentSender() );
            session.close();
            Log.d( TAG, "Session has been commited: " + packageInstaller.getMySessions() );
            return true;
        } catch( IOException e ) {
            Log.e( TAG, "", e );
            return false;
        }
    }
}
