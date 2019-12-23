package com.ghostsq.commander;

import java.util.Date;

import android.content.Context;
import android.text.format.DateFormat;

import com.ghostsq.commander.adapters.CommanderAdapter.Item;
import com.ghostsq.commander.utils.Utils;

public class FilterProps extends Query {
    public boolean include_matched;

    public boolean isMatched( Item item ) {
        return !(match( item ) ^ include_matched);
    }
    
    public String getString( Context ctx ) {
        return ctx.getString( include_matched ? R.string.show_matched : R.string.hide_matched) +
                ": " + super.getString( ctx );
    }
}
