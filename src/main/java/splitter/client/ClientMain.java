package splitter.client;

import splitter.client.controller.*;
import splitter.client.model.*;
import splitter.client.view.*;

import java.nio.file.Path;

/**
 * coordinates the Java client application and wires all models, views, and controllers
 */
public class ClientMain {
    private final SessionModel session;
    private final ConnectionModel connection;
    private final GroupListModel groupListModel;
    private final GroupModel groupModel;
    private final OutstandingModel outstandingModel;
    private final BillFormModel billFormModel;

    private final ServerConnection serverConnection;
    private final AppController appController;
    private final UsernameController usernameController;
    private final HomeController homeController;
    private final SyncController syncController;
    private final GroupAdminController groupAdminController;
    private final BillActionController billActionController;

    private final ErrorMessageView errorMessageView;
    private final ConfirmDialogView confirmDialogView;
    private final ConnectionBannerView bannerView;
    private final CreateGroupView createGroupView;
    private final JoinGroupView joinGroupView;
    private final GroupCodePromptView promptView;
    private final UsernameView usernameView;
    private final HomeView homeView;
    private final MemberListView memberListView;
    private final BillListView billListView;
    private final BillDetailsView billDetailsView;
    private final CreateBillView createBillView;
    private final GroupView groupView;

    /**
     * constructs a new ClientMain instance using the default configuration file path "session.cfg"
     */
    public ClientMain() {
        this(Path.of("session.cfg"));
    }

    /**
     * constructs a new ClientMain instance with the specified configuration file path
     *
     * @param sessionConfigFile the path to the session configuration file
     * @throws IllegalArgumentException if sessionConfigFile is null
     */
    public ClientMain(Path sessionConfigFile) {
        if (sessionConfigFile == null) {
            throw new IllegalArgumentException("sessionConfigFile cannot be null");
        }
        this.session = new SessionModel(sessionConfigFile);
        this.connection = new ConnectionModel();
        this.groupListModel = new GroupListModel();
        this.groupModel = new GroupModel();
        this.outstandingModel = new OutstandingModel(groupModel);
        this.billFormModel = new BillFormModel(groupModel, connection);

        this.errorMessageView = new ErrorMessageView();
        this.confirmDialogView = new ConfirmDialogView();
        this.bannerView = new ConnectionBannerView(connection);

        this.serverConnection = new ServerConnection(session, connection);
        this.appController = new AppController(session, groupModel, groupListModel, errorMessageView);

        this.usernameController = new UsernameController(serverConnection, session, appController, errorMessageView);
        this.homeController = new HomeController(serverConnection, session, groupModel, groupListModel, appController, errorMessageView);
        this.syncController = new SyncController(serverConnection, session, groupModel, groupListModel, appController);
        this.groupAdminController = new GroupAdminController(serverConnection, session, groupModel, appController, syncController, confirmDialogView, errorMessageView);
        this.billActionController = new BillActionController(serverConnection, groupModel, billFormModel, syncController, confirmDialogView, errorMessageView);

        this.createGroupView = new CreateGroupView(homeController);
        this.joinGroupView = new JoinGroupView(homeController, connection);
        this.promptView = new GroupCodePromptView(homeController);
        this.homeController.setGroupCodePromptView(promptView);

        this.usernameView = new UsernameView(usernameController, session, connection);
        this.homeView = new HomeView(homeController, groupListModel, session, connection, createGroupView, joinGroupView);

        this.memberListView = new MemberListView(groupModel, outstandingModel);
        this.billListView = new BillListView(billActionController, groupModel);
        this.billDetailsView = new BillDetailsView(billActionController, groupModel, connection);
        this.createBillView = new CreateBillView(billActionController, billFormModel);

        this.groupView = new GroupView(groupAdminController, groupModel, connection,
                memberListView, billListView, billDetailsView, createBillView, bannerView);

        this.appController.wire(usernameView, homeView, groupView, syncController);
    }

    /**
     * starts the client application and triggers initial session loading
     */
    public void start() {
        appController.start();
    }

    /**
     * returns the application controller managing screen transitions
     *
     * @return the AppController instance
     */
    public AppController getAppController() {
        return appController;
    }

    /**
     * returns the session model managing user credentials and saved group codes
     *
     * @return the SessionModel instance
     */
    public SessionModel getSession() {
        return session;
    }

    /**
     * returns the connection model tracking network connectivity status
     *
     * @return the ConnectionModel instance
     */
    public ConnectionModel getConnection() {
        return connection;
    }

    /**
     * returns the group model holding active group data and bill snapshots
     *
     * @return the GroupModel instance
     */
    public GroupModel getGroupModel() {
        return groupModel;
    }

    /**
     * returns the home view displaying the list of groups
     *
     * @return the HomeView instance
     */
    public HomeView getHomeView() {
        return homeView;
    }

    /**
     * returns the group view displaying members and bills for an active group
     *
     * @return the GroupView instance
     */
    public GroupView getGroupView() {
        return groupView;
    }

    /**
     * returns the username view displaying user registration and login forms
     *
     * @return the UsernameView instance
     */
    public UsernameView getUsernameView() {
        return usernameView;
    }

    /**
     * launches the standalone Java desktop client application
     *
     * @param args command line arguments passed to the program
     * @throws IllegalArgumentException if args is null
     */
    public static void main(String[] args) {
        if (args == null) {
            throw new IllegalArgumentException("args cannot be null");
        }
        ClientMain client = new ClientMain();
        client.start();
        System.out.println("Shared Expense Splitter client started.");
    }
}
