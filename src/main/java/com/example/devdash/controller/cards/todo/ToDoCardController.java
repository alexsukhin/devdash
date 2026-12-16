package com.example.devdash.controller.cards.todo;

import com.example.devdash.controller.cards.DashboardCard;
import com.example.devdash.helper.data.Session;
import com.example.devdash.helper.ui.Dialogs;
import com.example.devdash.model.todo.*;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Controller for the task panel: a backlog, and a board for the selected sprint.
 *
 * Author: Alexander Sukhin
 * Version: 31/08/2025
 */
public class ToDoCardController implements DashboardCard, TaskNodeFactory.Actions {

    private static final PseudoClass DROP_TARGET = PseudoClass.getPseudoClass("drop-target");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM");
    private static final KeyCombination NEW_TASK = new KeyCodeCombination(KeyCode.N, KeyCombination.SHORTCUT_DOWN);

    /** One column of the board: its root, its heading and the list inside it. */
    private record Column(VBox root, Label heading, ScrollPane scroll, VBox list) {
    }

    @FXML private VBox rootNode;
    @FXML private ComboBox<Sprint> sprintComboBox;
    @FXML private Label sprintDates;
    @FXML private Button finishSprintButton;
    @FXML private HBox board;

    private final int userId = Session.getInstance().getUserId();
    private final TaskModel taskModel = new TaskModel();
    private final SprintModel sprintModel = new SprintModel();
    private final TaskNodeFactory taskNodeFactory = new TaskNodeFactory(this);
    private final Map<TaskStatus, Column> columns = new EnumMap<>(TaskStatus.class);
    private final Label noSprint = new Label("Choose a sprint, or add one, to see its board here.");

    @FXML
    public void initialize() {
        for (TaskStatus status : TaskStatus.values()) columns.put(status, createColumn(status));
        noSprint.setWrapText(true);
        noSprint.getStyleClass().add("no-sprint");
        noSprint.setMaxHeight(Double.MAX_VALUE);
        noSprint.setPrefWidth(200);
        noSprint.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(noSprint, Priority.ALWAYS);

        List<Sprint> sprints = loadSprints();
        sprintComboBox.setValue(sprints.get(sprints.size() - 1)); // the latest one
        sprintComboBox.valueProperty().addListener((obs, old, selected) -> {
            if (selected != null) reload();
        });
        rootNode.sceneProperty().addListener((obs, old, scene) -> {
            if (scene != null) scene.getAccelerators().put(NEW_TASK, this::addTask);
        });
        reload();
    }

    private Column createColumn(TaskStatus status) {
        Label heading = new Label();
        heading.getStyleClass().add("column-heading");
        VBox list = new VBox();
        list.getStyleClass().add("column-list");
        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox root = new VBox(heading, scroll);
        if (status == TaskStatus.BACKLOG) {
            Button add = new Button("+ Add a card");
            add.getStyleClass().add("quiet");
            add.setTooltip(new Tooltip("Ctrl+N"));
            add.setOnAction(e -> addTask());
            root.getChildren().add(add);
        }
        root.getStyleClass().add("column");
        root.setMinWidth(0);
        root.setPrefWidth(100);
        HBox.setHgrow(root, Priority.ALWAYS);

        root.setOnDragOver(event -> {
            if (event.getDragboard().hasString()) event.acceptTransferModes(TransferMode.MOVE);
            event.consume();
        });
        root.setOnDragEntered(event -> root.pseudoClassStateChanged(DROP_TARGET, true));
        root.setOnDragExited(event -> root.pseudoClassStateChanged(DROP_TARGET, false));
        root.setOnDragDropped(event -> {
            // Text dragged in from another program is not a task
            boolean isTask = event.getGestureSource() instanceof Node && event.getDragboard().hasString()
                    && event.getDragboard().getString().matches("[0-9]{1,9}");
            if (isTask) {
                taskModel.moveTask(Integer.parseInt(event.getDragboard().getString()), status, selectedSprintId());
                reload();
            }
            event.setDropCompleted(isTask);
            event.consume();
        });
        return new Column(root, heading, scroll, list);
    }

    private List<Sprint> loadSprints() {
        List<Sprint> sprints = sprintModel.getSprintsForUser(userId);
        sprints.add(0, new Sprint(0, "No sprint", null, null));
        sprintComboBox.getItems().setAll(sprints);
        return sprints;
    }

    private int selectedSprintId() {
        Sprint selected = sprintComboBox.getValue();
        return selected != null ? selected.getId() : 0;
    }

    private void reload() {
        Sprint sprint = sprintComboBox.getValue();
        boolean hasSprint = selectedSprintId() != 0;
        sprintDates.setText(hasSprint ? sprint.getStartDate().format(DAY) + " to " + sprint.getEndDate().format(DAY) : "");
        finishSprintButton.setVisible(hasSprint);

        columns.values().forEach(column -> column.list().getChildren().clear());
        taskModel.getBacklogTasks(userId).forEach(task -> show(task, TaskStatus.BACKLOG));
        board.getChildren().setAll(columns.get(TaskStatus.BACKLOG).root());
        if (hasSprint) {
            taskModel.getTasksForSprint(sprint.getId()).forEach(task -> show(task, TaskStatus.of(task.getStatus())));
            for (TaskStatus status : TaskStatus.values()) {
                if (status == TaskStatus.TODO) board.getChildren().add(divider());
                if (status != TaskStatus.BACKLOG) board.getChildren().add(columns.get(status).root());
            }
        } else {
            board.getChildren().add(noSprint);
        }

        columns.forEach((status, column) -> {
            int count = column.list().getChildren().size();
            column.heading().setText(count == 0 ? status.toString() : status + " (" + count + ")");
            if (count > 0) return;
            Label empty = new Label(status == TaskStatus.BACKLOG ? "Nothing waiting." : emptyText(status));
            empty.setWrapText(true);
            empty.getStyleClass().addAll("dim", "column-empty");
            column.list().getChildren().add(empty);
        });
    }

    private static Node divider() {
        Region line = new Region();
        line.getStyleClass().add("board-divider");
        return line;
    }

    private static String emptyText(TaskStatus status) {
        return switch (status) {
            case TODO -> "Drag something here to line it up.";
            case IN_PROGRESS -> "Nothing under way.";
            default -> "Finished tasks land here.";
        };
    }

    private void show(Task task, TaskStatus status) {
        Column column = columns.get(status);
        Node node = taskNodeFactory.createTaskNode(task);
        node.focusedProperty().addListener((obs, old, focused) -> {
            if (focused) scrollTo(column, node);
        });
        column.list().getChildren().add(node);
    }

    private static void scrollTo(Column column, Node node) {
        double visible = column.scroll().getViewportBounds().getHeight();
        double hidden = column.list().getHeight() - visible;
        if (hidden <= 0) return;
        double top = column.scroll().getVvalue() * hidden;
        double wanted = Math.min(node.getBoundsInParent().getMinY(), Math.max(top, node.getBoundsInParent().getMaxY() - visible));
        column.scroll().setVvalue(wanted / hidden);
    }

    @Override
    public void step(Node row, int byColumns, int byRows) {
        List<Column> shown = columns.values().stream().filter(column -> column.root().getParent() == board).toList();
        for (int i = 0; i < shown.size(); i++) {
            int position = shown.get(i).list().getChildren().indexOf(row);
            if (position < 0) continue;
            // Going sideways skips columns without tasks
            for (int next = i + byColumns; next >= 0 && next < shown.size(); next += byColumns) {
                List<Node> tasks = shown.get(next).list().getChildren().filtered(node -> node.getUserData() != null);
                if (!tasks.isEmpty()) {
                    int target = Math.max(0, Math.min(position + byRows, tasks.size() - 1));
                    tasks.get(target).requestFocus();
                    return;
                }
                if (byColumns == 0) return;
            }
            return;
        }
    }

    @FXML
    private void addTask() {
        if (TaskDialog.show(null, selectedSprintId(), taskModel)) reload();
    }

    @Override
    public void edit(Task task) {
        if (TaskDialog.show(task, selectedSprintId(), taskModel)) reload();
        focus(task.getId());
    }

    @Override
    public void delete(Task task) {
        Node row = find(task.getId());
        if (row != null) step(row, 0, 1); // so the focus is not lost with the task
        Object next = row == null || rootNode.getScene().getFocusOwner() == null ? null : rootNode.getScene().getFocusOwner().getUserData();
        if (!taskModel.deleteTask(task.getId())) return;
        reload();
        if (next instanceof Integer id) focus(id);
    }

    @Override
    public void move(Task task, int by) {
        int target = TaskStatus.of(task.getStatus()).ordinal() + by;
        if (selectedSprintId() == 0 || target < 0 || target >= TaskStatus.values().length) return;
        taskModel.moveTask(task.getId(), TaskStatus.values()[target], selectedSprintId());
        reload();
        focus(task.getId());
    }

    private void focus(int taskId) {
        rootNode.getScene().getRoot().layout(); // new rows need a place before one can be scrolled to
        Node node = find(taskId);
        if (node != null) node.requestFocus();
    }

    private Node find(int taskId) {
        return columns.values().stream().flatMap(column -> column.list().getChildren().stream())
                .filter(node -> Integer.valueOf(taskId).equals(node.getUserData())).findFirst().orElse(null);
    }

    @FXML
    private void addSprint() {
        if (!SprintDialog.show(userId, sprintModel)) return;
        List<Sprint> sprints = loadSprints();
        int newest = sprints.stream().mapToInt(Sprint::getId).max().orElse(0);
        sprints.stream().filter(s -> s.getId() == newest).findFirst().ifPresent(sprintComboBox::setValue);
    }

    @FXML
    private void finishSprint() {
        Sprint selected = sprintComboBox.getValue();
        if (selectedSprintId() == 0) return;

        ButtonType finish = new ButtonType("Finish sprint", ButtonBar.ButtonData.OK_DONE);
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Tasks in Done will be deleted. Everything else goes back to the backlog.", finish, ButtonType.CANCEL);
        confirm.setTitle("Finish sprint");
        confirm.setHeaderText("Finish " + selected.getName() + "?");
        Dialogs.style(confirm);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != finish) return;

        sprintModel.finishSprint(selected.getId());
        sprintComboBox.setValue(loadSprints().get(0));
    }

    @Override
    public void close() {
        if (rootNode.getScene() != null) rootNode.getScene().getAccelerators().remove(NEW_TASK);
    }

    @Override
    public Node getView() {
        return rootNode;
    }
}
