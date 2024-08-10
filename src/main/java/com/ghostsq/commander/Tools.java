package com.ghostsq.commander;

import com.ghostsq.commander.adapters.CommanderAdapter;

public abstract class Tools {
    public final static int[] getIds() {
        int[] bia = {
            R.id.F1,
            R.id.F2,
            R.id.F3,
            R.id.F4,
            R.id.SF4,
            R.id.F5,
            R.id.F6,
            R.id.F7,
            R.id.F8,
            R.id.F9,
            R.id.F10,
            R.id.remount,
            R.id.sz,
            R.id.dirsz,
            R.id.eq,
            R.id.swap,
            R.id.tgl,
            R.id.enter,
            R.id.refresh,
            R.id.by_name,
            R.id.by_ext,
            R.id.by_size,
            R.id.by_date,
            R.id.hidden,
            R.id.sel_all,
            R.id.uns_all,
            R.id.add_fav,
            R.id.home,
            R.id.favs,
            R.id.sdcard,
            R.id.root,
            R.id.mount,
            R.id.menu,
            R.id.softkbd,
            R.id.search,
            R.id.filter,
            R.id.compare,
            R.id.totop,
            R.id.tobot,
            R.id.action_back,
            R.id.action_sort,
            R.id.action_select,
            R.id.file,
            R.id.new_zip
        };
        return bia;
    }

    public final static int getId( String cn ) {
        if( cn == null ) return 0;
        if( cn.equals( "F1"      ) ) return        R.id.F1;
        if( cn.equals( "F2"      ) ) return        R.id.F2;
        if( cn.equals( "F3"      ) ) return        R.id.F3;
        if( cn.equals( "F4"      ) ) return        R.id.F4;
        if( cn.equals( "SF4"     ) ) return        R.id.SF4;
        if( cn.equals( "F5"      ) ) return        R.id.F5;
        if( cn.equals( "F6"      ) ) return        R.id.F6;
        if( cn.equals( "F7"      ) ) return        R.id.F7;
        if( cn.equals( "F8"      ) ) return        R.id.F8;
        if( cn.equals( "F9"      ) ) return        R.id.F9;
        if( cn.equals( "F10"     ) ) return        R.id.F10;
        if( cn.equals( "eq"      ) ) return        R.id.eq;
        if( cn.equals( "tgl"     ) ) return        R.id.tgl;
        if( cn.equals( "sz"      ) ) return        R.id.sz;
        if( cn.equals( "by_name" ) ) return        R.id.by_name;
        if( cn.equals( "by_ext"  ) ) return        R.id.by_ext;
        if( cn.equals( "by_size" ) ) return        R.id.by_size;
        if( cn.equals( "by_date" ) ) return        R.id.by_date;
        if( cn.equals( "sel_all" ) ) return        R.id.sel_all;
        if( cn.equals( "uns_all" ) ) return        R.id.uns_all;
        if( cn.equals( "enter"   ) ) return        R.id.enter;
        if( cn.equals( "addfav"  ) ) return        R.id.add_fav;
        if( cn.equals( "remount" ) ) return        R.id.remount;
        if( cn.equals( "home"    ) ) return        R.id.home;
        if( cn.equals( "favs"    ) ) return        R.id.favs;
        if( cn.equals( "sdcard"  ) ) return        R.id.sdcard;
        if( cn.equals( "rootb"   ) ) return        R.id.root;
        if( cn.equals( "mount"   ) ) return        R.id.mount;
        if( cn.equals( "hidden"  ) ) return        R.id.hidden;
        if( cn.equals( "refresh" ) ) return        R.id.refresh;
        if( cn.equals( "softkbd" ) ) return        R.id.softkbd;
        if( cn.equals( "search"  ) ) return        R.id.search;
        if( cn.equals( "menu"    ) ) return        R.id.menu;
        if( cn.equals( "totop"   ) ) return        R.id.totop;
        if( cn.equals( "tobot"   ) ) return        R.id.tobot;
        if( cn.equals( "go_up"   ) ) return        R.id.action_back;
        if( cn.equals( "swap"    ) ) return        R.id.swap;
        if( cn.equals( "compare" ) ) return        R.id.compare;
        if( cn.equals( "filter"  ) ) return        R.id.filter;
        if( cn.equals( "dirsz"   ) ) return        R.id.dirsz;
        return 0;
    }

    public final static CommanderAdapter.Feature getFeature( int id_ ) {
        switch( id_ ) {
        case  R.id.F1:           return  CommanderAdapter.Feature.F1;
        case  R.id.F2:           return  CommanderAdapter.Feature.F2;
        case  R.id.F3:           return  CommanderAdapter.Feature.F3;
        case  R.id.F4:           return  CommanderAdapter.Feature.F4;
        case  R.id.SF4:          return  CommanderAdapter.Feature.SF4;
        case  R.id.F5:           return  CommanderAdapter.Feature.F5;
        case  R.id.F6:           return  CommanderAdapter.Feature.F6;
        case  R.id.F7:           return  CommanderAdapter.Feature.F7;
        case  R.id.F8:           return  CommanderAdapter.Feature.F8;
        case  R.id.F9:           return  CommanderAdapter.Feature.F9;
        case  R.id.F10:          return  CommanderAdapter.Feature.F10;
        case  R.id.eq:           return  CommanderAdapter.Feature.EQ;
        case  R.id.tgl:          return  CommanderAdapter.Feature.TGL;
        case  R.id.swap:         return  CommanderAdapter.Feature.TGL;
        case  R.id.sz:           return  CommanderAdapter.Feature.SZ;
        case  R.id.by_name:      return  CommanderAdapter.Feature.BY_NAME;
        case  R.id.by_ext:       return  CommanderAdapter.Feature.BY_EXT;
        case  R.id.by_size:      return  CommanderAdapter.Feature.BY_SIZE;
        case  R.id.by_date:      return  CommanderAdapter.Feature.BY_DATE;
        case  R.id.action_select:
        case  R.id.sel_all:
        case  R.id.uns_all:      return  CommanderAdapter.Feature.SEL_UNS;
        case  R.id.enter:        return  CommanderAdapter.Feature.ENTER;
        case  R.id.add_fav:      return  CommanderAdapter.Feature.ADD_FAV;
        case  R.id.remount:      return  CommanderAdapter.Feature.REMOUNT;
        case  R.id.home:         return  CommanderAdapter.Feature.HOME;
        case  R.id.favs:         return  CommanderAdapter.Feature.FAVS;
        case  R.id.sdcard:       return  CommanderAdapter.Feature.SDCARD;
        case  R.id.root:         return  CommanderAdapter.Feature.ROOT;
        case  R.id.mount:        return  CommanderAdapter.Feature.MOUNT;
        case  R.id.hidden:       return  CommanderAdapter.Feature.HIDDEN;
        case  R.id.refresh:      return  CommanderAdapter.Feature.REFRESH;
        case  R.id.softkbd:      return  CommanderAdapter.Feature.SOFTKBD;
        case  R.id.search:       return  CommanderAdapter.Feature.SEARCH;
        case  R.id.menu:         return  CommanderAdapter.Feature.MENU;
        case  R.id.totop:
        case  R.id.tobot:
        case  R.id.action_back:  return  CommanderAdapter.Feature.SCROLL;
        case  R.id.action_sort:  return  CommanderAdapter.Feature.SORTING;
        case  R.id.file:
        case  R.id.compare:      return  CommanderAdapter.Feature.REAL;
        case  R.id.filter:       return  CommanderAdapter.Feature.FILTER;
        case  R.id.dirsz:        return  CommanderAdapter.Feature.DIRSIZES;
        case  R.id.new_zip:      return  CommanderAdapter.Feature.MKZIP;
        }
        return null;
    }

    public final static String getCodeName( int id_ ) {
        switch( id_ ) {
        case  R.id.F1:           return  "F1";
        case  R.id.F2:           return  "F2";
        case  R.id.F3:           return  "F3";
        case  R.id.F4:           return  "F4";
        case  R.id.SF4:          return "SF4";
        case  R.id.F5:           return  "F5";
        case  R.id.F6:           return  "F6";
        case  R.id.F7:           return  "F7";
        case  R.id.F8:           return  "F8";
        case  R.id.F9:           return  "F9";
        case  R.id.F10:          return  "F10";
        case  R.id.eq:           return  "eq";
        case  R.id.tgl:          return  "tgl";
        case  R.id.sz:           return  "sz";
        case  R.id.by_name:      return  "by_name";
        case  R.id.by_ext:       return  "by_ext";
        case  R.id.by_size:      return  "by_size";
        case  R.id.by_date:      return  "by_date";
        case  R.id.sel_all:      return  "sel_all";
        case  R.id.uns_all:      return  "uns_all";
        case  R.id.enter:        return  "enter";
        case  R.id.add_fav:      return  "addfav";
        case  R.id.remount:      return  "remount";
        case  R.id.home:         return  "home";
        case  R.id.favs:         return  "favs";
        case  R.id.sdcard:       return  "sdcard";
        case  R.id.root:         return  "rootb";
        case  R.id.mount:        return  "mount";
        case  R.id.hidden:       return  "hidden";
        case  R.id.refresh:      return  "refresh";
        case  R.id.softkbd:      return  "softkbd";
        case  R.id.search:       return  "search";
        case  R.id.menu:         return  "menu";
        case  R.id.totop:        return  "totop";
        case  R.id.tobot:        return  "tobot";
        case  R.id.action_back:  return  "go_up";
        case  R.id.swap:         return  "swap";
        case  R.id.compare:      return  "compare";
        case  R.id.filter:       return  "filter";
        case  R.id.dirsz:        return  "dirsz";
        }
        return null;
    }

    public final static char getBoundKey( int id ) {
        switch( id ) {
        case  R.id.F1:           return  '1';
        case  R.id.F2:           return  '2';
        case  R.id.F3:           return  '3';
        case  R.id.F4:           return  '4';
        case  R.id.SF4:          return   0;
        case  R.id.F5:           return  '5';
        case  R.id.F6:           return  '6';
        case  R.id.F7:           return  '7';
        case  R.id.F8:           return  '8';
        case  R.id.F9:           return  '9';
        case  R.id.F10:          return  '0';
        case  R.id.eq:           return  '=';
        case  R.id.tgl:          return  0;
        case  R.id.sz:           return  '"';
        case  R.id.by_name:      return  0;
        case  R.id.by_ext:       return  0;
        case  R.id.by_size:      return  0;
        case  R.id.by_date:      return  0;
        case  R.id.sel_all:      return  '+';
        case  R.id.uns_all:      return  '-';
        case  R.id.enter:        return  0;
        case  R.id.add_fav:      return  '*';
        case  R.id.remount:      return  0;
        case  R.id.search:       return  '/';
        case  R.id.swap:         return  '~';
        case  R.id.compare:      return  '%';
        case  R.id.filter:       return  '^';
        case  R.id.dirsz:        return  '#';
        }
        return 0;
    }

    public final static int getCaptionRId( int id_ ) {
        switch( id_ ) {
        case  R.id.F1:           return  R.string.F1;
        case  R.id.F2:           return  R.string.F2;
        case  R.id.F3:           return  R.string.F3;
        case  R.id.F4:           return  R.string.F4;
        case  R.id.SF4:          return  R.string.SF4;
        case  R.id.F5:           return  R.string.F5;
        case  R.id.F6:           return  R.string.F6;
        case  R.id.F7:           return  R.string.F7;
        case  R.id.F8:           return  R.string.F8;
        case  R.id.F9:           return  R.string.F9;
        case  R.id.F10:          return  R.string.F10;
        case  R.id.eq:           return  R.string.eq;
        case  R.id.tgl:          return  R.string.tgl;
        case  R.id.sz:           return  R.string.sz;
        case  R.id.by_name:      return  R.string.sort_by_name_b;
        case  R.id.by_ext:       return  R.string.sort_by_ext_b;
        case  R.id.by_size:      return  R.string.sort_by_size_b;
        case  R.id.by_date:      return  R.string.sort_by_date_b;
        case  R.id.sel_all:      return  R.string.select_b;
        case  R.id.uns_all:      return  R.string.unselect_b;
        case  R.id.enter:        return  R.string.enter_b;
        case  R.id.add_fav:      return  R.string.add_fav_b;
        case  R.id.remount:      return  R.string.remount_b;
        case  R.id.home:         return  R.string.home;
        case  R.id.favs:         return  R.string.favs;
        case  R.id.sdcard:       return  R.string.sdcard;
        case  R.id.root:         return  R.string.root;
        case  R.id.mount:        return  R.string.mount_b;
        case  R.id.hidden:       return  R.string.hidden;
        case  R.id.refresh:      return  R.string.refresh;
        case  R.id.softkbd:      return  R.string.softkbd;
        case  R.id.search:       return  R.string.search_file;
        case  R.id.menu:         return  R.string.menu;
        case  R.id.totop:        return  R.string.go_top;
        case  R.id.tobot:        return  R.string.go_end;
        case  R.id.action_back:  return  R.string.go_up;
        case  R.id.swap:         return  R.string.swap;
        case  R.id.compare:      return  R.string.compare;
        case  R.id.filter:       return  R.string.filter;
        case  R.id.dirsz:        return  R.string.dirsz;
        }
        return 0;
    }

    public final static boolean getVisibleDefault( int id_ ) {
        switch( id_ ) {
        case  R.id.F1:           return  true;
        case  R.id.F2:           return  true;
        case  R.id.F3:           return  true;
        case  R.id.F4:           return  true;
        case  R.id.SF4:          return  false;
        case  R.id.F5:           return  true;
        case  R.id.F6:           return  true;
        case  R.id.F7:           return  true;
        case  R.id.F8:           return  true;
        case  R.id.F9:           return  true;
        case  R.id.F10:          return  true;
        case  R.id.eq:           return  true;
        case  R.id.tgl:          return  false;
        case  R.id.sz:           return  false;
        case  R.id.by_name:      return  true;
        case  R.id.by_ext:       return  true;
        case  R.id.by_size:      return  true;
        case  R.id.by_date:      return  true;
        case  R.id.home:         return  true;
        case  R.id.remount:      return  true;
        case  R.id.sel_all:      return  true;
        case  R.id.uns_all:      return  true;
        case  R.id.search:       return  true;
        case  R.id.swap:         return  true;
        case  R.id.compare:      return  true;
        case  R.id.filter:       return  true;
        case  R.id.dirsz:        return  true;
        }
        return false;
    }

    public final static String getIcon( int id_ ) {
        switch( id_ ) {
        case  R.id.F1:           return  "🆘";
        case  R.id.F2:           return  "🆎";
        case  R.id.F3:           return  "👀";
        case  R.id.F4:           return  "📝";
        case  R.id.SF4:          return  "🆕";
        case  R.id.F5:           return  "▶";
        case  R.id.F6:           return  "⏩";
        case  R.id.F7:           return  "📂";
        case  R.id.F8:           return  "🔥";
        case  R.id.F9:           return  "🔧";
        case  R.id.F10:          return  "🏁";
        case  R.id.eq:           return  "↔";
        case  R.id.tgl:          return  "🔄";
        case  R.id.sz:           return  "📏";
        case  R.id.by_name:      return  "🇳";
        case  R.id.by_ext:       return  "🇪";
        case  R.id.by_size:      return  "🇸";
        case  R.id.by_date:      return  "🇩";
        case  R.id.sel_all:      return  "✅";
        case  R.id.uns_all:      return  "❎";
        case  R.id.enter:        return  "🪧";
        case  R.id.add_fav:      return  "⭐";
        case  R.id.remount:      return  "👣";
        case  R.id.home:         return  "🏠";
        case  R.id.favs:         return  "🔖";
        case  R.id.sdcard:       return  "📲";
        case  R.id.root:         return  "🤖";
        case  R.id.mount:        return  "🧩";
        case  R.id.hidden:       return  "👁";
        case  R.id.refresh:      return  "🔃";
        case  R.id.softkbd:      return  "⌨";
        case  R.id.search:       return  "🔦";
        case  R.id.menu:         return  "Ⓜ";
        case  R.id.totop:        return  "⤴";
        case  R.id.tobot:        return  "⤵";
        case  R.id.action_back:  return  "🔙";
        case  R.id.swap:         return  "🔁";
        case  R.id.compare:      return  "⚖";
        case  R.id.filter:       return  "☔";
        case  R.id.dirsz:        return  "📐";
        }
        return null;
    }

}
