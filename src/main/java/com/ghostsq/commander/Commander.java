/**
 *	This interface to abstract the commander's main executable from its utilities such as adapters 
 */
package com.ghostsq.commander;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Message;

import com.ghostsq.commander.adapters.Engine;
import com.ghostsq.commander.utils.Credentials;

/**
 * @author Ghost Squared
 *
 */
public interface Commander {
    public final static int REQUEST_CODE_PREFERENCES = 1, REQUEST_CODE_SRV_FORM = 2;    
    
	final static int UNKNOWN = 0, GO_ON = 0,
	                 ABORT   = 1,
	                 REPLACE = 2, REPLACE_OLD = 0X20,
	                 SKIP    = 4,
                     APPLY_ALL   = 8,
	                 REPLACE_ALL = 8|2,
	                 SKIP_ALL    = 8|4;
	
    /**
     *   notifyMe() "what" constants:
     *   OPERATION_STARTED                     is sent when an operation starts
     *   OPERATION_FAILED                      always show message (default if not provided)  
     *   OPERATION_COMPLETED                   show message if provided)
     *   OPERATION_COMPLETED_REFRESH_REQUIRED  also make the adapter reread
     *   OPERATION_FAILED_LOGIN_REQUIRED       show user/pass dialog and pass the identity to the adapter with 
     *                                         the string as passed in the first parameter
     */
	public final static int  OPERATION_IN_PROGRESS = 0,
	                         OPERATION_STARTED = -1, 
	                         OPERATION_FAILED = -2, 
	                         OPERATION_COMPLETED = -3, 
	                         OPERATION_COMPLETED_REFRESH_REQUIRED = -4,
                             OPERATION_FAILED_LOGIN_REQUIRED = -5,
                             OPERATION_SUSPENDED_FILE_EXIST = -6,
                             OPERATION_FAILED_REFRESH_REQUIRED = -7;
	
	public final static int  OPERATION_REPORT_IMPORTANT = 870;

    public final static int  OPEN = 903, OPEN_WITH = 902, SEND_TO = 236, COPY_NAME = 390, FAV_FLD = 414, SHRCT_CMD = 269;
    
    public final static String NOTIFY_COOKIE = "cookie", NOTIFY_SPEED = "speed", NOTIFY_TASK = "task", NOTIFY_CRD = "crd", 
            NOTIFY_POSTO = "posto", NOTIFY_URI = "uri", NOTIFY_MOVE = "move",
			SRC_DATE = "src_dt", DST_DATE = "dst_dt", SRC_SIZE = "src_sz", DST_SIZE = "dst_sz";

    public final static String MESSAGE_STRING  = "STRING";
    
    public final static String NAVIGATE_ACTION = "com.ghostsq.commander.NAVIGATE";
    public final static String NOTIFY_ACTION   = "com.ghostsq.commander.NOTIFY";
    public final static String MESSAGE_EXTRA   = "com.ghostsq.commander.MESSAGE";
    public final static String RENAME_ACTION   = "com.ghostsq.commander.RENAME";

    public final static int  ACTIVITY_REQUEST_FOR_NOTIFY_RESULT = 695; 
    public final static int  ACTIVITY_REQUEST_CREATE_SHORTCUT = 269;
    public final static int  REQUEST_OPEN_DOCUMENT_TREE  = 935;
    
    /**
     * Retrieves the current UI {@link Context} associated with the Commander application host.
     * <p>
     * <b>When to call:</b><br>
     * Called by file adapters, engines, dialogs, or helper classes when they require an Android {@code Context}
     * (e.g., to load string/drawable resources, access shared preferences, or resolve system services).
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>A background engine or adapter needs to display a localized error or progress message.</li>
     *   <li>It calls {@code commander.getContext()} to retrieve the activity context.</li>
     *   <li>It fetches the resource string using {@code context.getString(R.string.some_message)}.</li>
     * </ol>
     * </p>
     *
     * @return The active {@link Context} of the main Commander UI activity.
     */
    public Context getContext();

    /**
     * Issues an Android {@link Intent} to launch an external Activity or system component.
     * <p>
     * <b>When to call:</b><br>
     * Called when an adapter or UI action needs to open an external application, launch a settings activity,
     * or request system pickers (e.g. Storage Access Framework tree picker).
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User clicks to open application preferences or request directory permissions.</li>
     *   <li>An intent is constructed (e.g., {@code Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)}).</li>
     *   <li>The caller invokes {@code commander.issue(intent, REQUEST_OPEN_DOCUMENT_TREE)}.</li>
     *   <li>If {@code ret > 0}, the commander calls {@code startActivityForResult(in, ret)}; otherwise {@code startActivity(in)}.</li>
     * </ol>
     * </p>
     *
     * @param in  The {@link Intent} to be launched.
     * @param ret The request code for activity result handling. If greater than zero,
     *            {@code startActivityForResult(in, ret)} is called; otherwise {@code startActivity(in)} is called.
     */
    public void issue( Intent in, int ret );

    /**
     * Displays an error message to the user in an alert dialog on the UI thread.
     * <p>
     * <b>When to call:</b><br>
     * Called when a critical failure or operation error occurs that requires immediate user attention via an alert dialog.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>An adapter fails to connect to a remote server or encounters an I/O error during initialization.</li>
     *   <li>The adapter invokes {@code commander.showError("Connection timed out")}.</li>
     *   <li>The commander pops up an error alert dialog displaying the message.</li>
     * </ol>
     * </p>
     *
     * @param msg The error message text to be displayed in the alert dialog.
     */
    public void    showError( String msg );

    /**
     * Displays an informational message to the user in a message dialog or popup.
     * <p>
     * <b>When to call:</b><br>
     * Called to present general information, status notes, or completion details to the user.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>A background process or action completes successfully (e.g., benchmark or checksum creation).</li>
     *   <li>The caller invokes {@code commander.showInfo("Calculated MD5: 9a8b7c...")}.</li>
     *   <li>An informational dialog displays the result text to the user.</li>
     * </ol>
     * </p>
     *
     * @param msg The informational message text to display.
     */
    public void    showInfo( String msg );

    /**
     * Requests the commander UI host to display a managed dialog by its ID.
     * <p>
     * <b>When to call:</b><br>
     * Called when a predefined system or application dialog (such as login dialogs, file conflict prompts, or server setup forms) needs to be shown.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>An FTP/SFTP adapter attempts access and receives an authentication failure.</li>
     *   <li>The adapter triggers a credential input dialog by calling {@code commander.showDialog(R.id.dialog_login)}.</li>
     *   <li>The commander opens the requested dialog to prompt the user for input.</li>
     * </ol>
     * </p>
     *
     * @param dialog_id The resource or internal ID of the dialog to be displayed.
     */
    public void    showDialog( int dialog_id );
	
    /**
     * Navigates the current file panel to the specified URI destination and optionally selects a target item.
     * <p>
     * <b>When to call:</b><br>
     * Called when changing the active directory, opening a folder/archive, or returning from a sub-directory or server configuration.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User taps on a directory or bookmark item, or an operation finishes creating a new directory.</li>
     *   <li>The caller invokes {@code commander.Navigate(targetUri, credentials, "NewFolder")}.</li>
     *   <li>The current list panel re-initializes its adapter for {@code targetUri}, loads contents, and scrolls to/selects "NewFolder".</li>
     * </ol>
     * </p>
     *
     * @param uri        The destination {@link Uri} path to navigate to (e.g., local folder, zip archive, or remote server URL).
     * @param crd        Optional {@link Credentials} required for authenticated locations (e.g., FTP, SMB, SFTP).
     * @param positionTo Optional item name within the target location to automatically focus/select upon loading.
     */
    public void    Navigate( Uri uri, Credentials crd, String positionTo );
	
    /**
     * Dispatches and executes a UI command as if it were directly triggered by user action.
     * <p>
     * <b>When to call:</b><br>
     * Called when programmatic execution of a UI menu action, toolbar shortcut, or context command is required.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>A shortcut key press or contextual button event is received.</li>
     *   <li>The handler calls {@code commander.dispatchCommand(Commander.FAV_FLD)}.</li>
     *   <li>The commander executes the corresponding internal command handler for adding a favorite folder.</li>
     * </ol>
     * </p>
     *
     * @param id The command identifier to execute (e.g., {@link #OPEN}, {@link #OPEN_WITH}, {@link #SEND_TO}, {@link #COPY_NAME}, {@link #FAV_FLD}).
     */
    public void dispatchCommand( int id );	
	
    /**
     * Opens and executes/views the file item specified by the given URI using an appropriate viewer or external application.
     * <p>
     * <b>When to call:</b><br>
     * Called when the user taps on a file item to open, view, or launch it with external intent handlers or internal viewers.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User clicks on a file item in the file manager list panel.</li>
     *   <li>The list click listener resolves the item's {@link Uri} and credentials.</li>
     *   <li>The caller invokes {@code commander.Open(fileUri, credentials)}.</li>
     *   <li>The commander resolves MIME types, prepares content streams if necessary, and starts an intent to open the file.</li>
     * </ol>
     * </p>
     *
     * @param uri The {@link Uri} of the file to open.
     * @param crd Optional {@link Credentials} required to access the file source.
     */
    public void Open( Uri uri, Credentials crd );

    /**
     * Retrieves the user's resolution decision when a background operation is suspended due to a file existence conflict.
     * <p>
     * <b>When to call:</b><br>
     * Called by a waiting background {@link Engine} thread after sending an {@link #OPERATION_SUSPENDED_FILE_EXIST} notification to the UI.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>A file copy engine detects that a file already exists at the target destination.</li>
     *   <li>The engine sends an {@link #OPERATION_SUSPENDED_FILE_EXIST} message to the UI handler and waits.</li>
     *   <li>The UI displays a conflict dialog ("Replace", "Skip", "Replace All", "Skip All", "Cancel").</li>
     *   <li>Upon user selection, the engine calls {@code commander.getResolution()} to read the chosen conflict resolution strategy.</li>
     * </ol>
     * </p>
     *
     * @return The conflict resolution choice code: one of {@link #ABORT}, {@link #REPLACE}, {@link #REPLACE_ALL}, {@link #SKIP}, or {@link #SKIP_ALL}.
     */
    public int getResolution();

    /**
     * Receives progress, status, and completion notifications from background engines or worker handlers.
     * <p>
     * <b>When to call:</b><br>
     * Called periodically or upon operation lifecycle events by background task handlers to communicate progress
     * and status back to the main UI thread.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>A background {@link Engine} task executes a file operation.</li>
     *   <li>Periodically, the engine constructs a {@link Message} containing:
     *     <ul>
     *       <li>{@code what}: Event type (e.g., {@link #OPERATION_IN_PROGRESS}, {@link #OPERATION_COMPLETED}, {@link #OPERATION_FAILED}).</li>
     *       <li>{@code arg1}, {@code arg2}: Progress percentages (0–100).</li>
     *       <li>{@code obj}: Description string or data bundle in {@code Message.obj} with key {@link #MESSAGE_STRING}.</li>
     *       <li>{@code getData()}: Extra data bundle (e.g., {@link #NOTIFY_TASK}, {@link #NOTIFY_COOKIE}, {@link #NOTIFY_SPEED}).</li>
     *     </ul>
     *   </li>
     *   <li>The worker handler invokes {@code commander.notifyMe(message)}.</li>
     *   <li>The commander updates UI progress bars, status labels, or notifications accordingly.</li>
     * </ol>
     * </p>
     *
     * @param m The {@link Message} object containing operation status, progress details, and metadata payload.
     * @return {@code true} if it is safe to clean up and destroy the background worker thread; {@code false} if the thread must remain active.
     */
    public boolean notifyMe( Message m );
    
    /**
     * Starts and enqueues a background task engine for asynchronous execution.
     * <p>
     * <b>When to call:</b><br>
     * Called when a new background file operation (such as copying, moving, deleting, packing, or extracting files)
     * needs to be launched.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User initiates a background action (e.g., deleting selected files).</li>
     *   <li>The panel or adapter instantiates a specialized {@link Engine} (e.g., {@code DeleteEngine}).</li>
     *   <li>The caller invokes {@code commander.startEngine(engine)}.</li>
     *   <li>The commander delegates the task to the background work service ({@code IBackgroundWork.start(engine)}).</li>
     * </ol>
     * </p>
     *
     * @param e The {@link Engine} instance representing the background file task to execute.
     * @return {@code true} if the engine was successfully accepted and started by the background service; {@code false} if the background service is unavailable.
     */
    public boolean startEngine( Engine e );

    /**
     * Stops and cancels a running background engine identified by its task ID.
     * <p>
     * <b>When to call:</b><br>
     * Called when an ongoing background file task needs to be aborted or canceled.
     * </p>
     * <p>
     * <b>Workflow Example:</b>
     * <ol>
     *   <li>User taps "Cancel" on a task progress dialog or ongoing background operation notification.</li>
     *   <li>The task's unique ID {@code task_id} is retrieved.</li>
     *   <li>The caller invokes {@code commander.stopEngine(task_id)}.</li>
     *   <li>The commander delegates cancellation to the background service ({@code IBackgroundWork.stopEngine(task_id)}).</li>
     * </ol>
     * </p>
     *
     * @param task_id Unique identifier of the background engine task to stop.
     * @return {@code true} if the engine cancellation request was successfully processed; {@code false} otherwise.
     */
    public boolean stopEngine( long task_id );
}
