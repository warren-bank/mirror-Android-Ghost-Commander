package com.ghostsq.commander.adapters;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.SparseBooleanArray;
import android.view.ContextMenu;
import android.widget.AbsListView;
import android.widget.AdapterView;

import com.ghostsq.commander.Commander;
import com.ghostsq.commander.FilterProps;
import com.ghostsq.commander.SearchProps;
import com.ghostsq.commander.utils.Credentials;
import com.ghostsq.commander.utils.LsItem;
import com.ghostsq.commander.utils.Utils;

import java.io.Closeable;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Date;

/**
 * <code>CommanderAdapter</code> interface
 * @author Ghost Squared (ghost.sq2@gmail.com)
 * <p>
 * All the adapters should extend {@link CommanderAdapterBase}
 * which implements this interface.
 * <p>
 * Most of the methods are asynchronous.
 * They start a new thread which sends Message objects
 * which is routed to the {@link Commander#notifyMe Commander.notifyMe( Message m )}
 * 
 */
public interface CommanderAdapter {

    /**
     *   An instance of the following Item class to be returned by ListAdapter's getItem() override 
     *   @see android.widget.ListAdapter#getItem
     */
    public class Item {
        public  String    name = "";
        public  Date      date = null;
        public  long      size = -1;
        public  boolean   dir = false, sel = false;
        public  String    attr = "", mime, linkTarget = null;
        public  Uri       uri = null;
        public  Object    origin = null;
        private String    prefix = null;
        public  int       icon_id = -1;
        private Drawable  thumbnail;
        private long      thumbnailUsed;
        public  int       colorCache = 0, width = -1, height = -1, position = -1;
        public  boolean   need_thumb = false, no_thumb = false, thumb_is_icon = false, thumb_pending = false;
        public  Item() {}
        public  Item( String name_ )    { name = name_; }
        public        Uri      getUri()                   { return uri != null ? uri : ( origin instanceof Uri ? (Uri)origin : null ); }
        public        String   getDispName()              {
            if( linkTarget == null )
                return name;
            return name + LsItem.LINK_PTR + linkTarget;
        }
        public        void     setPrefix( String pfx )    { prefix = Utils.str( pfx ) ? Utils.mbAddSl( pfx ) : pfx; }
        public        String   getPath()  /* relative */  { return prefix == null ? name : prefix + name; }
        public  final boolean  isThumbNail()              { return thumbnail != null; }
        public  final Drawable getThumbNail()             { thumbnailUsed = System.currentTimeMillis(); return thumbnail; }
        public  final void     setThumbNail( Drawable t ) { thumbnailUsed = System.currentTimeMillis(); thumbnail = t; thumb_pending = false; }
        public  final void     setIcon( Drawable t ) { setThumbNail( t ); thumb_is_icon = true; }
        public  final boolean  remThumbnailIfOld( int ttl ) { 
            if( thumbnail != null && !need_thumb && System.currentTimeMillis() - thumbnailUsed > ttl ) {
                thumbnail = null;
                return true;
            }
            return false;
        }
        @Override
        public String toString() {
            return name;
        }
    }
    
    /**
     * Initializes the adapter with a reference to the main {@link Commander} host instance.
     * <p>
     * <b>When to call:</b><br>
     * Call this method immediately after constructing an adapter via its default constructor,
     * typically within adapter factory methods (e.g., {@link CA#CreateAdapter}).
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>An adapter factory instantiates a specific adapter (e.g., {@code FTPAdapter}).</li>
     *   <li>The factory invokes {@code adapter.Init(commander)} to attach UI callbacks, context, and engine invocation handlers.</li>
     * </ol>
     * </p>
     * 
     * @param c The main {@link Commander} host interface.
     * @see CA#CreateAdapter
     */
    public void Init( Commander c );

    /**
     * Returns the URI scheme implemented by this adapter.
     * <p>
     * <b>When to call:</b><br>
     * Called by URI routers, navigation handlers, or adapter factories to determine if this adapter supports a given URI scheme.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User enters a URL such as {@code "ftp://example.com/"}.</li>
     *   <li>The caller queries available adapters using {@code getScheme()} to select {@code FTPAdapter}.</li>
     * </ol>
     * </p>
     * 
     * @return The URI scheme string (e.g., {@code "file"}, {@code "ftp"}, {@code "sftp"}, {@code "smb"}, {@code "zip"}).
     */
    public String getScheme();

    /**
     * Returns a human-readable text description of the adapter's current data source or location.
     * <p>
     * <b>When to call:</b><br>
     * Called when updating the panel title bar, status header, or location summary text.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>Active file panel refreshes its UI header.</li>
     *   <li>It calls {@code getDescription(0)} to display text like {@code "Internal Storage"} or {@code "FTP: user@server.com"}.</li>
     * </ol>
     * </p>
     * 
     * @param flags Reserved for future use.
     * @return Text describing the resource source.
     */
    public String getDescription( int flags );

    /**
     * Passively sets the target URI of the resource without fetching directory contents.
     * <p>
     * <b>When to call:</b><br>
     * Call this method when assigning or updating the working URI target of the adapter without triggering an immediate re-read.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>Restoring saved panel state or setting up adapter target path prior to performing an isolated operation.</li>
     * </ol>
     * </p>
     * 
     * @param uri The URI of the resource to work with.
     */
    public void setUri( Uri uri );
    
    /**
     * Retrieves the current base URI from the adapter.
     * <p>
     * <b>When to call:</b><br>
     * Called whenever the active panel or system needs the current directory URI (without sensitive credentials).
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User performs an action that needs the current folder location.</li>
     *   <li>The panel calls {@code getUri()} and appends relative filenames to build full target URIs.</li>
     * </ol>
     * </p>
     * 
     * @return Current adapter URI (without credentials). Use {@link #getCredentials()} to obtain credentials separately.
     */
    public Uri getUri();
	
    /**
     * Output modes bitwise flags.
     */
    public final static int MODE_WIDTH = 0x000001, NARROW_MODE = 0x000000,     WIDE_MODE = 0x000001,
                          MODE_DETAILS = 0x000002, SIMPLE_MODE = 0x000000, DETAILED_MODE = 0x000002,
                          MODE_FINGERF = 0x000004,   SLIM_MODE = 0x000000,      FAT_MODE = 0x000004,
                          MODE_HIDDEN  = 0x000008,   SHOW_MODE = 0x000000,     HIDE_MODE = 0x000008,
                        MODE_SORT_DIR  = 0x000040,    SORT_ASC = 0x000000,      SORT_DSC = 0x000040,
                            MODE_CASE  = 0x000080,   CASE_SENS = 0x000000,   CASE_IGNORE = 0x000080,
                             MODE_ATTR = 0x000300,     NO_ATTR = 0x000000,     SHOW_ATTR = 0x000100, ATTR_ONLY = 0x0200,
                             MODE_ROOT = 0x000400,  BASIC_MODE = 0x000000,     ROOT_MODE = 0x000400,
                            MODE_TRASH = 0x000800, DELETE_MODE = 0x000000,  TOTRASH_MODE = 0x000800,
                            MODE_ICONS = 0x003000,   TEXT_MODE = 0x000000,     ICON_MODE = 0x001000, ICON_TINY = 0x2000,
                            LIST_STATE = 0x010000,  STATE_IDLE = 0x000000,    STATE_BUSY = 0x010000,
                            MODE_CLONE = 0x020000, NORMAL_MODE = 0x000000,    CLONE_MODE = 0x020000,
                            MODE_DIRSZ = 0x040000,    NO_DIRSZ = 0x000000,    SHOW_DIRSZ = 0x040000,
                             MODE_OPSM = 0x080000,   OPSM_FLAT = 0x000000,      OP_AS_SM = 0x080000,
                          MODE_SORTING = 0x700000,   SORT_NAME = 0x000000,
                                                     SORT_EXT  = 0x100000,
                                                     SORT_SIZE = 0x200000,
                                                     SORT_DATE = 0x400000,
                                                     SORT_ACCD = 0x500000,
                          SET_TBN_SIZE = 0x01000000,
                         SET_FONT_SIZE = 0x02000000;

	/**
     * To set the desired adapter mode or pass some extra data.
     * <p>The mode is about how the adapter outputs the entries
     * @param mask - could be one of the following
     *  <p>     {@code MODE_WIDTH}    wide when there are enough space, narrow to output the data in two line to save the space
     *  <p>     {@code MODE_DETAILS}  to output the item details besides just the name
     *  <p>     {@code MODE_FINGERF}  to enlarge the item view
     *  <p>     {@code MODE_HIDDEN}   to show hidden files
     *  <p>     {@code MODE_SORTING}  rules how the entries are sorted
     *  <p>     {@code MODE_SORT_DIR} direction of the sorting
     *  <p>     {@code MODE_CASE}     to honor the case in the sorting
     *  <p>     {@code MODE_ATTR}     to show additional attributes
     *  <p>     {@code MODE_ROOT}     to show the root and mount in the home adapter
     *  <p>     {@code MODE_ICONS}    to show the file icons
     *  <p>     {@code MODE_OPSM}     file operations as a submenu of the context menu
     *  <p>     {@code LIST_STATE}    set the current state taken from {@link AbsListView.OnScrollListener#onScrollStateChanged}
     *  <p>     {@code SET_TBN_SIZE}  to pass the integer - the size of the thubnails
     *  <p>     {@code SET_FONT_SIZE} to pass the font size
     * @param mode - the real value. See the bits above
     * @return the current mode
     */
    public int setMode( int mask, int mode );
    
    /**
     * Retrieves all active mode bitwise flags.
     * <p>
     * <b>When to call:</b><br>
     * Called by UI list adapters or panel view controllers to query active settings.
     * </p>
     * 
     * @return Active mode bitwise flags.
     */
    public int getMode();
    
    /**
     * Retrieves active mode bitwise flags filtered by the specified mask.
     * <p>
     * <b>When to call:</b><br>
     * Called to query specific display or sorting mode flags.
     * </p>
     * 
     * @param mask Bitmask of settings to query.
     * @return Filtered mode flags.
     */
    public int getMode( int mask );

    /**
     * Populates an Android context menu with items appropriate for the selected file item.
     * <p>
     * <b>When to call:</b><br>
     * Triggered when the user long-presses an item in the file panel list view.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User long-presses a file entry in the file list.</li>
     *   <li>Android triggers context menu creation.</li>
     *   <li>The panel delegates to {@code populateContextMenu(menu, acmi, num)} to add context actions like "Open With", "Send To", or "Permissions".</li>
     * </ol>
     * </p>
     * 
     * @param menu Context menu object to populate via {@code menu.add()}.
     * @param acmi Context menu info identifying the target item.
     * @param num  Current active mode flags.
     */
    public void populateContextMenu( ContextMenu menu, AdapterView.AdapterContextMenuInfo acmi, int num );

    /**
     * Context menu item group identifier constants.
     */
    public final static int CM_NAVIGATION = 0, CM_INFO = 1, CM_OPERATION = 2, CM_SPECIAL = 3, CM_INTEGRATION = 4, CM_INTERACTION = 5;
    
    /**
     * Feature capability enum probed by {@link #hasFeature(Feature)}.
     */
    public enum Feature {
        FS,     // native file system
        LOCAL,  // located at the device
        REAL,   // not virtual/UI, etc.
        F1,     // show tool buttons 1..0 ...
        F2,
        F3,
        F4,
        SF4,
        F5,
        F6,
        F7,
        F8,
        F9,
        F10,
        EQ,     // show tool button "Show same location in other panel"
        PANEL_CTR, // control panel's behavior
        SZ,     // able to show info on an item
        SORTING,// can sort
        BY_NAME,// show sorting mode tool buttons...
        BY_EXT,
        BY_SIZE,
        BY_DATE,
        SEL_UNS,// can select and unselect items
        ENTER,  // can open an item
        ADD_FAV,// an be added to faves
        REMOUNT,
        HOME,
        FAVS,
        SDCARD,
        ROOT,
        MOUNT,
        HIDDEN,
        REFRESH,
        SOFTKBD,
        SEARCH,
        MENU,
        SEND,
        CHECKABLE,
        SCROLL,
        MULT_RENAME,    // can rename multiple items
        FILTER,         // can filter
        RECEIVER,       // implements the new receiver 
        DIRSIZES,       // can show directory sizes
        MKZIP,          // can make a zip
        TOUCH,          // can change a timestamp
        SHOWS_PERM,     // shows UNIX style file permission
        RENAME,         // item rename
        DELETE,         // item delete
        BY_ACCESS_DATE
    }
    
    /**
     * Queries whether this adapter supports a specific feature capability.
     * <p>
     * <b>When to call:</b><br>
     * Called by UI toolbars, menu controllers, and action handlers to dynamically enable or disable features.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>Toolbar updates its action buttons.</li>
     *   <li>It checks {@code adapter.hasFeature(Feature.MKZIP)} before displaying the "Create ZIP" button.</li>
     * </ol>
     * </p>
     * 
     * @param feature The {@link Feature} to query.
     * @return {@code true} if the feature is supported; {@code false} otherwise.
     */
    public boolean hasFeature( Feature feature );

    /**
     * Sets user credentials to be used for authentication during remote operations.
     * <p>
     * <b>When to call:</b><br>
     * Called when connecting to protected network locations (FTP, SFTP, SMB) or updating saved credentials.
     * </p>
     * 
     * @param crd The {@link Credentials} object containing authentication information.
     */
    public void setCredentials( Credentials crd );

    /**
     * Obtains the current credentials stored in the adapter.
     * <p>
     * <b>When to call:</b><br>
     * Called when authentication credentials are required to connect or transfer files to/from a remote server.
     * </p>
     * 
     * @return The active {@link Credentials} object.
     */
    public Credentials getCredentials();
    
    /**
     * Asynchronously reads and populates content entries for a given folder URI.
     * <p>
     * <b>When to call:</b><br>
     * Called when navigating to a new directory or refreshing the active panel list view.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>Active panel opens directory {@code uri}.</li>
     *   <li>Calls {@code readSource(uri, "itemToSelect.txt")}.</li>
     *   <li>The adapter launches a background thread to fetch directory entries and notifies {@link Commander#notifyMe(android.os.Message)} upon completion.</li>
     * </ol>
     * </p>
     * 
     * @param uri The folder URI to read; if {@code null}, refreshes the current location.
     * @param pass_back_on_done Optional item name to automatically select after loading completes.
     * @return {@code true} if reading was initiated successfully; {@code false} otherwise.
     */
    public boolean readSource( Uri uri, String pass_back_on_done );

    /**
     * Triggers the default action on the item at the specified list position.
     * <p>
     * <b>When to call:</b><br>
     * Called when the user single-taps or selects an item in the file list panel.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User taps an item at {@code position}.</li>
     *   <li>If the item is a folder, {@code openItem(position)} calls {@link Commander#Navigate(Uri, Credentials, String)}.</li>
     *   <li>If the item is a file, it calls {@link Commander#Open(Uri, Credentials)}.</li>
     * </ol>
     * </p>
     * 
     * @param position Index of the target item in the list view.
     */
    public void openItem( int position );
	
    /**
     * Returns the item name or path at the specified list position.
     * <p>
     * <b>When to call:</b><br>
     * Called when constructing status bar descriptions, copy targets, or title headers for selected items.
     * </p>
     * 
     * @param position List index of the item (starts from 1; 0 represents the parent link {@code ".."} ).
     * @param full If {@code true}, returns full relative/absolute path; if {@code false}, returns display name.
     * @return String representation of the item.
     */
    public String getItemName( int position, boolean full );    

    /**
     * Returns the URI of an item at the specified position.
     * <p>
     * <b>When to call:</b><br>
     * Called when resolving the full target URI of a file item for opening, copying, or processing.
     * </p>
     * 
     * @param position List index of the item.
     * @return Full item URI (without embedded credentials).
     */
    public Uri getItemUri( int position );    

    /**
     * Initiates asynchronous calculation of directory sizes or item info for selected items.
     * <p>
     * <b>When to call:</b><br>
     * Called when the user requests folder size calculation or item details.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User selects multiple folders and clicks "Calculate Sizes".</li>
     *   <li>The panel calls {@code reqItemsSize(checkedItems)}.</li>
     *   <li>The adapter launches a calculation thread and notifies {@link Commander#notifyMe(android.os.Message)} when done.</li>
     * </ol>
     * </p>
     * 
     * @param cis Sparse boolean array of checked list item indices.
     */
    public void reqItemsSize( SparseBooleanArray cis );
    
    /**
     * Renames or duplicates a single item at the specified list position.
     * <p>
     * <b>When to call:</b><br>
     * Called when the user confirms a single-item rename or copy dialog.
     * </p>
     * 
     * @param position Index of the item in the list.
     * @param newName Target new name for the item.
     * @param copy If {@code true}, duplicates the file preserving old name; if {@code false}, renames it.
     * @return {@code true} if operation succeeded; {@code false} otherwise.
     */
    public boolean renameItem( int position, String newName, boolean copy );
    
    /**
     * Performs batch renaming of selected items using a regex pattern and replacement mask.
     * <p>
     * <b>When to call:</b><br>
     * Called when the multi-rename tool is executed on checked items (requires {@link Feature#MULT_RENAME}).
     * </p>
     * 
     * @param cis Checked list item indices to rename.
     * @param pattern Regular expression pattern to match.
     * @param replace_to Replacement pattern mask.
     * @return {@code true} if batch rename succeeded; {@code false} otherwise.
     */
    public boolean renameItems( SparseBooleanArray cis, String pattern, String replace_to );
	
    /**
     * Initiates copying or moving of checked items from this adapter to a target adapter.
     * <p>
     * <b>When to call:</b><br>
     * Called when transferring files between dual panels.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User checks files in the active panel and taps "Copy" targeting the opposite panel's adapter.</li>
     *   <li>Source adapter calls {@code copyItems(checked, targetAdapter, false)}.</li>
     *   <li>Source adapter collects file URIs and passes them to {@link #receiveItems(String[], int)}.</li>
     * </ol>
     * </p>
     * 
     * @param cis Checked list item indices to copy or move.
     * @param to Destination {@link CommanderAdapter} receiving the files.
     * @param move If {@code true}, performs a move operation; if {@code false}, performs a copy operation.
     * @return {@code true} if transfer was successfully initiated; {@code false} otherwise.
     * @see #receiveItems
     */
    public boolean copyItems( SparseBooleanArray cis, CommanderAdapter to, boolean move );
	
    /**
     * Transfer mode constants used by {@link #receiveItems(String[], int)}.
     */
    public final static int MODE_COPY = 0;
    public final static int MODE_MOVE = 1;
    public final static int MODE_DEL_SRC_DIR = 2;
    public final static int MODE_MOVE_DEL_SRC_DIR = 3;
    public final static int MODE_REPORT_AS_MOVE = 4;

    /**
     * Receives file URIs transferred from another adapter and writes them into this adapter's active directory.
     * <p>
     * <b>When to call:</b><br>
     * Called by a source adapter or background transfer engine during file copy/move operations.
     * </p>
     * 
     * @param fileURIs Array of source file URI strings to transfer.
     * @param move_mode Transfer mode (e.g., {@link #MODE_COPY}, {@link #MODE_MOVE}).
     * @return {@code true} if transfer succeeded; {@code false} otherwise.
     */
    public boolean receiveItems( String[] fileURIs, int move_mode );

    /**
     * Obtains the receiver implementation interface for file reception.
     * 
     * @return Receiver interface for item transfers.
     * @deprecated Use {@link #getReceiver(Uri)} instead.
     */
    /* TODO: Plan to remove all usages:
     * Step 1: Refactor call sites in Engine.java, AppsAdapter.java, FTPEngines.java,
     *         sftp/CopyFromEngine.java, smb/CopyFromEngine.java, ZipAdapter.java, and RootAdapter.java
     *         to use getReceiver(Uri dir) or the modern IReceiver interface.
     * Step 2: Update background WorkerHandler message routing to interact with IReceiver instead of Engines.IReciever.
     * Step 3: Remove getReceiver() overrides from CommanderAdapterBase and all concrete adapter implementations.
     * Step 4: Delete this getReceiver() method declaration from CommanderAdapter interface.
     */
    @Deprecated
    public Engines.IReciever getReceiver();

    /**
     * Creates an {@link IReceiver} object capable of receiving transferred entries to a specific directory URI.
     * <p>
     * <b>When to call:</b><br>
     * Called during background transfers targeting a specific sub-directory URI.
     * </p>
     * 
     * @param dir Target directory URI.
     * @return An {@link IReceiver} instance for receiving entries.
     */
    public IReceiver getReceiver( Uri dir );
	
    /**
     * Resolves complete {@link Item} metadata for a given file URI.
     * <p>
     * <b>When to call:</b><br>
     * Called off the UI thread by background engines needing detailed attributes (size, modification date, MIME type).
     * </p>
     * 
     * @param fileURI Target file URI.
     * @return An {@link Item} object populated with metadata.
     */
    public Item getItem( Uri fileURI );

    /**
     * Opens an {@link InputStream} to read content from the specified item URI starting at a given byte offset.
     * <p>
     * <b>When to call:</b><br>
     * Called by file viewers, checksum generators, or copy engines to read content data.
     * </p>
     * 
     * @param item_URI Target item URI.
     * @param skip Byte offset from which to begin reading.
     * @return Readable {@link InputStream}. The caller must invoke {@link #closeStream(Closeable)} when finished.
     */
    public InputStream getContent( Uri item_URI, long skip );

    /**
     * Opens an {@link InputStream} to read content from the specified item URI from the beginning.
     * <p>
     * <b>When to call:</b><br>
     * Equivalent to calling {@code getContent(item_URI, 0)}.
     * </p>
     * 
     * @param item_URI Target item URI.
     * @return Readable {@link InputStream}. The caller must invoke {@link #closeStream(Closeable)} when finished.
     */
    public InputStream getContent( Uri item_URI );

    /**
     * Opens an {@link OutputStream} to write content to the specified item URI.
     * <p>
     * <b>When to call:</b><br>
     * Called by file editors or file copy engines to write data to a target URI.
     * </p>
     * 
     * @param item_URI Target file URI.
     * @return Writable {@link OutputStream}. The caller must invoke {@link #closeStream(Closeable)} when finished.
     */
    public OutputStream saveContent( Uri item_URI );
    
    /**
     * Closes an input or output stream obtained via {@link #getContent} or {@link #saveContent}.
     * <p>
     * <b>When to call:</b><br>
     * Call in a {@code finally} block immediately after completing stream read/write operations.
     * </p>
     * 
     * @param s Stream object to close.
     */
    public void closeStream( Closeable s );

    /**
     * Creates a new empty file with the given name in the current directory.
     * <p>
     * <b>When to call:</b><br>
     * Called when the user initiates a "Create File" action.
     * </p>
     * 
     * @param name File name to create.
     * @return {@code true} if file creation succeeded; {@code false} otherwise.
     */
    public boolean createFile( String name );

    /**
     * Creates a new directory with the given name in the current location.
     * <p>
     * <b>When to call:</b><br>
     * Called when the user initiates a "Create Directory" action.
     * </p>
     * 
     * @param name Directory name to create.
     */
    public void createFolder( String name );

    /**
     * Deletes selected files or directories.
     * <p>
     * <b>When to call:</b><br>
     * Called when the user confirms a file deletion request.
     * </p>
     * 
     * @param cis Sparse boolean array of checked list item indices to delete.
     * @return {@code true} if deletion was initiated; {@code false} otherwise.
     */
    public boolean deleteItems( SparseBooleanArray cis );
    
    /**
     * Executes a specialized command on selected items.
     * <p>
     * <b>When to call:</b><br>
     * Called when triggering custom adapter commands (e.g., creating archives, calculating checksums).
     * </p>
     * 
     * @param command_id Command ID to execute.
     * @param cis Checked list item indices.
     */
    public void doIt( int command_id, SparseBooleanArray cis );

    /**
     * Handles activity results for external intents launched by this adapter.
     * <p>
     * <b>When to call:</b><br>
     * Called from {@code FileCommander.onActivityResult} when returning from external permission or auth activities.
     * </p>
     * 
     * @param requestCode Activity request code.
     * @param resultCode Result status code.
     * @param data Intent result data payload.
     * @return {@code true} if the result was handled by this adapter; {@code false} otherwise.
     */
    public boolean handleActivityResult( int requestCode, int resultCode, Intent data );
    
    /**
     * Terminates active background operations managed by this adapter.
     * <p>
     * <b>When to call:</b><br>
     * Called prior to destroying the adapter to abort active background threads.
     * </p>
     */
    public void terminateOperation();

    /**
     * Prepares the adapter for destruction and releases resources.
     * <p>
     * <b>When to call:</b><br>
     * Called when replacing the adapter or closing the file panel.
     * </p>
     */
    public void prepareToDestroy();
	
    /**
     * Retrieves current filename filter properties.
     * <p>
     * <b>When to call:</b><br>
     * Called to inspect current filter settings on adapters supporting {@link Feature#FILTER}.
     * </p>
     * 
     * @return Current {@link FilterProps} object.
     */
    public FilterProps getFilter();

    /**
     * Applies filename filter properties to the adapter content.
     * <p>
     * <b>When to call:</b><br>
     * Called when setting search wildcard/regex patterns to filter displayed list items.
     * </p>
     * 
     * @param filter Target {@link FilterProps} configuration.
     */
    public void setFilter( FilterProps filter );

    /**
     * Cancels the active item filter.
     * <p>
     * <b>When to call:</b><br>
     * Called when clearing filename filters to show all directory contents.
     * </p>
     */
    public void cancelFilter();

    /**
     * Retrieves active search properties.
     * <p>
     * <b>When to call:</b><br>
     * Called when inspecting active search state for adapters supporting {@link Feature#SEARCH}.
     * </p>
     * 
     * @return Active {@link SearchProps} configuration.
     */
    public SearchProps getSearch();

    /**
     * Sets the specified last-modified timestamp on checked items.
     * <p>
     * <b>When to call:</b><br>
     * Called when executing touch/timestamp update operations (requires {@link Feature#TOUCH}).
     * </p>
     * 
     * @param time Target modification time in milliseconds since epoch.
     * @param cis Checked item indices to update.
     */
    public void setTimestamp( long time, SparseBooleanArray cis );

    /**
     * Returns the error message string from the most recent failed operation.
     * <p>
     * <b>When to call:</b><br>
     * Called after an operation failure to log details or display error alerts.
     * </p>
     * 
     * @return Error message text of the latest failure.
     */
    public String getLatestError();
}
