package com.ghostsq.commander.adapters;

import android.os.Build;

import java.io.File;
import java.util.Date;

public class FileItem extends CommanderAdapter.Item implements FSEngines.IFileItem {
    public boolean needAttrs = false;
    public FileItem( File f ) {
        origin = f;
        name = f.getName();
        dir  = f.isDirectory();
        if( android.os.Build.VERSION.SDK_INT > Build.VERSION_CODES.Q ) {
            this.needAttrs = true;
            return;
        }
        if( !dir )
            size = f.length();
        long msFileDate = f.lastModified();
        if( msFileDate != 0 )
            date = new Date( msFileDate );
    }
    @Override
    public File f() {
        return origin != null ? (File)origin : null;
    }
}
