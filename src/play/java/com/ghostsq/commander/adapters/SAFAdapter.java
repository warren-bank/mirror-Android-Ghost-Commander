package com.ghostsq.commander.adapters;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.SparseBooleanArray;

public class SAFAdapter extends CommanderAdapterBase {
    public final static Uri ENT_URI = Uri.parse( "saf:" );
    public final static String ORG_SCHEME = "saf";

    public SAFAdapter( Context ctx_ ) {
        super( ctx_ );
    }

    public boolean showingPUPs() {
        return false;
    }
    public static Uri getBestUri( Context ctx, String path ) {
        return null;
    }

    public static String getPath( Context ctx, Uri u, boolean dir ) {
        return null;
    }

    public static boolean isTreeUri( Uri uri ) {
        return false;
    }

    public static String getPathRelativeToRoot( Uri uri ) {
        return null;
    }

    public static String getUserFriendlyURI( Context ctx, Uri content_uri ) {
        return null;
    }

    public final Uri getItemOpenableUri( int position, boolean try_as_file ) {
        return null;
    }

    public static String getVolumeInfo( Context ctx, Uri u, boolean as_html ) {
        return null;
    }

    public static boolean hasPersisted( Context ctx ) {
        return false;
    }

    public static Intent getDocTreeIntent() {
        return null;
    }

    public static void setPickingGenericModeOn() {
    }

    @Override
    public Object getItem( int position ) {
        return null;
    }

    @Override
    public String getScheme() {
        return "";
    }

    @Override
    public void setUri( Uri uri ) {

    }

    @Override
    public Uri getUri() {
        return null;
    }

    @Override
    public boolean readSource( Uri uri, String pass_back_on_done ) {
        return false;
    }

    @Override
    public void openItem( int position ) {

    }

    @Override
    public String getItemName( int position, boolean full ) {
        return "";
    }

    @Override
    public void reqItemsSize( SparseBooleanArray cis ) {

    }

    @Override
    public boolean renameItem( int position, String newName, boolean copy ) {
        return false;
    }

    @Override
    public boolean copyItems( SparseBooleanArray cis, CommanderAdapter to, boolean move ) {
        return false;
    }

    @Override
    public boolean receiveItems( String[] fileURIs, int move_mode ) {
        return false;
    }

    @Override
    public boolean createFile( String name ) {
        return false;
    }

    @Override
    public void createFolder( String name ) {

    }

    @Override
    public boolean deleteItems( SparseBooleanArray cis ) {
        return false;
    }
}
