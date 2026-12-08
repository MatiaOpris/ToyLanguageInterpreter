package gui;

import controller.Controller;
import controller.IController;
import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import model.ProgramCatalog;
import model.state.ISymbolTable;
import model.state.MapTypeEnvironment;
import model.state.ProgramState;
import model.statement.IStatement;
import model.type.IType;
import model.value.IValue;
import repository.IRepository;
import repository.Repository;

import java.io.IOException;
import java.util.*;

public class GuiApplication extends Application {

    private record ProgramEntry(int number, String category, IStatement statement) {
    }

    private Stage primaryStage;
    private final List<ProgramEntry> catalog = new ArrayList<>();
    private String activeCategory = "ALL";
    private ProgramEntry selectedEntry;

    // Inspector state
    private IController controller;
    private ProgramEntry loadedEntry;
    private Integer selectedProgramStateId;

    // Inspector UI controls
    private Label inspectorTitleLabel;
    private Label threadsBadgeLabel;
    private HBox threadSelectorBox;
    private ListView<String> stackListView;
    private Label stackCountLabel;
    private TableView<Map.Entry<String, String>> symbolTableView;
    private Label symbolCountLabel;
    private TableView<Map.Entry<Integer, String>> heapTableView;
    private Label heapCountLabel;
    private ListView<String> outputListView;
    private Label outputCountLabel;
    private ListView<String> fileTableListView;
    private Label fileCountLabel;
    private Label statusLabel;
    private Button oneStepBtn;
    private Button runAllBtn;
    private Label inspectorErrorLabel;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        loadCatalog();

        stage.setTitle("Toy Language Interpreter — Archive");
        stage.setMinWidth(980);
        stage.setMinHeight(680);

        showCatalogScene();
        stage.show();
    }

    private void loadCatalog() {
        List<IStatement> examples = ProgramCatalog.getHardcodedExamples();
        String[] categories = {
                "BASICS",       // Ex 1: int v; v=2; print(v)
                "BASICS",       // Ex 2: arithmetic
                "CONTROL FLOW", // Ex 3: if
                "FILES",        // Ex 4: file I/O
                "HEAP",         // Ex 5: heap alloc
                "HEAP",         // Ex 6: read heap
                "HEAP",         // Ex 7: write heap
                "HEAP",         // Ex 8: heap ref
                "CONTROL FLOW", // Ex 9: while
                "HEAP",         // Ex 10: garbage collector
                "CONCURRENCY"   // Ex 11: fork
        };
        for (int i = 0; i < examples.size(); i++) {
            String cat = i < categories.length ? categories[i] : "GENERAL";
            catalog.add(new ProgramEntry(i + 1, cat, examples.get(i)));
        }
        if (!catalog.isEmpty()) {
            selectedEntry = catalog.getFirst();
        }
    }

    private void showCatalogScene() {
        BorderPane root = new BorderPane();

        // Top Dark Header (Editorial Maison Archive style)
        VBox headerText = new VBox(2);
        headerText.setAlignment(Pos.CENTER);
        Label monogram = new Label("TL");
        monogram.getStyleClass().add("brand-monogram");
        Label title = new Label("TOY LANGUAGE ARCHIVE");
        title.getStyleClass().add("brand-title");
        Label subtitle = new Label("PROGRAM CATALOG · SELECT TO INSPECT");
        subtitle.getStyleClass().add("brand-subtitle");
        headerText.getChildren().addAll(monogram, title, subtitle);

        StackPane topBar = new StackPane(headerText);
        topBar.getStyleClass().add("editorial-bar");

        // Category Filter Strip
        HBox filterStrip = new HBox(8);
        filterStrip.setAlignment(Pos.CENTER_LEFT);
        filterStrip.getStyleClass().add("selector-strip");

        Label filterLabel = new Label("COLLECTION");
        filterLabel.getStyleClass().add("section-micro-label");
        filterStrip.getChildren().add(filterLabel);

        Region spacer = new Region();
        spacer.setMinWidth(8);
        filterStrip.getChildren().add(spacer);

        VBox programListContainer = new VBox(10);
        programListContainer.setPadding(new Insets(18, 24, 18, 24));

        Label errorBanner = new Label();
        errorBanner.getStyleClass().add("error-banner");
        errorBanner.setVisible(false);
        errorBanner.setManaged(false);

        Label bottomSelectionLabel = new Label();
        bottomSelectionLabel.getStyleClass().add("bar-status-text");

        String[] filters = {"ALL", "BASICS", "CONTROL FLOW", "FILES", "HEAP", "CONCURRENCY"};
        List<Button> filterButtons = new ArrayList<>();
        for (String filter : filters) {
            Button btn = new Button(filter);
            btn.getStyleClass().add(filter.equals(activeCategory) ? "pill-btn-active" : "pill-btn");
            btn.setOnAction(e -> {
                activeCategory = filter;
                for (Button fb : filterButtons) {
                    fb.getStyleClass().setAll(fb.getText().equals(activeCategory) ? "pill-btn-active" : "pill-btn");
                }
                populateProgramCards(programListContainer, bottomSelectionLabel, errorBanner);
            });
            filterButtons.add(btn);
            filterStrip.getChildren().add(btn);
        }

        VBox topSection = new VBox(topBar, filterStrip, errorBanner);
        root.setTop(topSection);

        ScrollPane scrollPane = new ScrollPane(programListContainer);
        scrollPane.setFitToWidth(true);
        root.setCenter(scrollPane);

        populateProgramCards(programListContainer, bottomSelectionLabel, errorBanner);

        // Bottom Dark Action Bar
        HBox bottomBar = new HBox(12);
        bottomBar.setAlignment(Pos.CENTER_LEFT);
        bottomBar.getStyleClass().add("editorial-bar");

        Region bottomSpacer = new Region();
        HBox.setHgrow(bottomSpacer, Priority.ALWAYS);

        Button inspectBtn = new Button("+  LOAD & INSPECT");
        inspectBtn.getStyleClass().add("bar-primary-btn");
        inspectBtn.setOnAction(e -> {
            if (selectedEntry != null) {
                loadAndOpenInspector(selectedEntry, errorBanner);
            }
        });

        bottomBar.getChildren().addAll(bottomSelectionLabel, bottomSpacer, inspectBtn);
        root.setBottom(bottomBar);

        Scene scene = new Scene(root, 1080, 740);
        applyCss(scene);
        primaryStage.setScene(scene);
    }

    private void populateProgramCards(VBox container, Label bottomLabel, Label errorBanner) {
        container.getChildren().clear();
        List<ProgramEntry> filtered = catalog.stream()
                .filter(p -> activeCategory.equals("ALL") || p.category().equals(activeCategory))
                .toList();

        if (selectedEntry != null && !filtered.contains(selectedEntry) && !filtered.isEmpty()) {
            selectedEntry = filtered.getFirst();
        }
        updateBottomCatalogLabel(bottomLabel);

        for (ProgramEntry entry : filtered) {
            VBox card = new VBox(6);
            boolean isSelected = entry.equals(selectedEntry);
            card.getStyleClass().add(isSelected ? "program-card-selected" : "program-card");

            HBox metaRow = new HBox(10);
            metaRow.setAlignment(Pos.CENTER_LEFT);
            Label idx = new Label(String.format("EX %02d", entry.number()));
            idx.getStyleClass().add("program-index");
            Label cat = new Label("·  " + entry.category());
            cat.getStyleClass().add("program-category");
            Region metaSpacer = new Region();
            HBox.setHgrow(metaSpacer, Priority.ALWAYS);
            Label chevron = new Label(isSelected ? "SELECTED" : "›");
            chevron.getStyleClass().add("program-category");
            metaRow.getChildren().addAll(idx, cat, metaSpacer, chevron);

            Label code = new Label(entry.statement().toString());
            code.getStyleClass().add("code-text");
            code.setWrapText(true);

            card.getChildren().addAll(metaRow, code);
            card.setOnMouseClicked(e -> {
                selectedEntry = entry;
                errorBanner.setVisible(false);
                errorBanner.setManaged(false);
                populateProgramCards(container, bottomLabel, errorBanner);
                if (e.getClickCount() == 2) {
                    loadAndOpenInspector(entry, errorBanner);
                }
            });
            container.getChildren().add(card);
        }
    }

    private void updateBottomCatalogLabel(Label bottomLabel) {
        if (selectedEntry == null) {
            bottomLabel.setText("NO PROGRAM SELECTED");
        } else {
            bottomLabel.setText(String.format("SELECTED: EX %02d · %s", selectedEntry.number(), selectedEntry.category()));
        }
    }

    private void loadAndOpenInspector(ProgramEntry entry, Label errorBanner) {
        try {
            ISymbolTable<String, IType> typeEnvironment = new MapTypeEnvironment();
            entry.statement().typecheck(typeEnvironment);
        } catch (Exception ex) {
            errorBanner.setText("Typecheck failed for EX " + entry.number() + ": " + ex.getMessage());
            errorBanner.setVisible(true);
            errorBanner.setManaged(true);
            return;
        }

        initializeControllerFor(entry);
        showInspectorScene();
    }

    private void initializeControllerFor(ProgramEntry entry) {
        this.loadedEntry = entry;
        ProgramState initialState = ProgramCatalog.createProgramState(entry.statement());
        this.selectedProgramStateId = initialState.id();
        IRepository repository = new Repository("log" + entry.number() + ".txt");
        repository.addProgramState(initialState);
        this.controller = new Controller(repository);
    }

    private void showInspectorScene() {
        BorderPane root = new BorderPane();

        // Top Bar
        Button backBtn = new Button("‹  ARCHIVE");
        backBtn.getStyleClass().add("bar-back-btn");
        backBtn.setOnAction(e -> showCatalogScene());

        inspectorTitleLabel = new Label(String.format("PROGRAM EX %02d · %s", loadedEntry.number(), loadedEntry.category()));
        inspectorTitleLabel.getStyleClass().add("brand-title");

        threadsBadgeLabel = new Label("THREADS: 1");
        threadsBadgeLabel.getStyleClass().add("brand-subtitle");

        BorderPane topBar = new BorderPane();
        topBar.getStyleClass().add("editorial-bar");
        topBar.setLeft(backBtn);
        topBar.setCenter(inspectorTitleLabel);
        topBar.setRight(threadsBadgeLabel);
        BorderPane.setAlignment(backBtn, Pos.CENTER_LEFT);
        BorderPane.setAlignment(inspectorTitleLabel, Pos.CENTER);
        BorderPane.setAlignment(threadsBadgeLabel, Pos.CENTER_RIGHT);

        // Thread ID Selector Strip (mirrors S / M / L / XL buttons)
        HBox selectorStrip = new HBox(10);
        selectorStrip.setAlignment(Pos.CENTER_LEFT);
        selectorStrip.getStyleClass().add("selector-strip");

        Label threadLabel = new Label("PROGRAM STATE ID");
        threadLabel.getStyleClass().add("section-micro-label");

        threadSelectorBox = new HBox(8);
        threadSelectorBox.setAlignment(Pos.CENTER_LEFT);
        selectorStrip.getChildren().addAll(threadLabel, threadSelectorBox);

        inspectorErrorLabel = new Label();
        inspectorErrorLabel.getStyleClass().add("error-banner");
        inspectorErrorLabel.setVisible(false);
        inspectorErrorLabel.setManaged(false);

        root.setTop(new VBox(topBar, selectorStrip, inspectorErrorLabel));

        // Center Editorial Cards Grid
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(14);
        grid.setPadding(new Insets(18, 24, 18, 24));

        for (int c = 0; c < 3; c++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(33.33);
            col.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(col);
        }
        RowConstraints row1 = new RowConstraints();
        row1.setPercentHeight(56);
        row1.setVgrow(Priority.ALWAYS);
        RowConstraints row2 = new RowConstraints();
        row2.setPercentHeight(44);
        row2.setVgrow(Priority.ALWAYS);
        grid.getRowConstraints().addAll(row1, row2);

        stackListView = new ListView<>();
        stackCountLabel = new Label("0");
        VBox stackCard = createCard("EXECUTION STACK", stackCountLabel, stackListView);

        symbolTableView = createKeyValueTable("VARIABLE", "VALUE");
        symbolCountLabel = new Label("0");
        VBox symbolCard = createCard("SYMBOL TABLE", symbolCountLabel, symbolTableView);

        heapTableView = createHeapTable();
        heapCountLabel = new Label("0");
        VBox heapCard = createCard("HEAP TABLE", heapCountLabel, heapTableView);

        outputListView = new ListView<>();
        outputCountLabel = new Label("0");
        VBox outputCard = createCard("OUTPUT", outputCountLabel, outputListView);

        fileTableListView = new ListView<>();
        fileCountLabel = new Label("0");
        VBox fileCard = createCard("FILE TABLE", fileCountLabel, fileTableListView);

        grid.add(stackCard, 0, 0);
        grid.add(symbolCard, 1, 0);
        grid.add(heapCard, 2, 0);
        grid.add(outputCard, 0, 1, 2, 1);
        grid.add(fileCard, 2, 1);

        root.setCenter(grid);

        // Bottom Dark Action Bar
        HBox bottomBar = new HBox(10);
        bottomBar.setAlignment(Pos.CENTER_LEFT);
        bottomBar.getStyleClass().add("editorial-bar");

        statusLabel = new Label("READY");
        statusLabel.getStyleClass().add("bar-status-text");

        Region bottomSpacer = new Region();
        HBox.setHgrow(bottomSpacer, Priority.ALWAYS);

        Button resetBtn = new Button("RESET");
        resetBtn.getStyleClass().add("bar-secondary-btn");
        resetBtn.setOnAction(e -> {
            inspectorErrorLabel.setVisible(false);
            inspectorErrorLabel.setManaged(false);
            initializeControllerFor(loadedEntry);
            refreshInspector();
        });

        runAllBtn = new Button("RUN ALL");
        runAllBtn.getStyleClass().add("bar-secondary-btn");
        runAllBtn.setOnAction(e -> handleRunAll());

        oneStepBtn = new Button("+  ONE STEP");
        oneStepBtn.getStyleClass().add("bar-primary-btn");
        oneStepBtn.setOnAction(e -> handleOneStep());

        bottomBar.getChildren().addAll(statusLabel, bottomSpacer, resetBtn, runAllBtn, oneStepBtn);
        root.setBottom(bottomBar);

        refreshInspector();

        Scene scene = new Scene(root, 1140, 760);
        applyCss(scene);
        primaryStage.setScene(scene);
    }

    private VBox createCard(String title, Label countLabel, Control content) {
        VBox card = new VBox(10);
        card.getStyleClass().add("editorial-card");
        VBox.setVgrow(content, Priority.ALWAYS);

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("card-header-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        countLabel.getStyleClass().add("card-header-count");
        header.getChildren().addAll(titleLbl, spacer, countLabel);

        card.getChildren().addAll(header, content);
        return card;
    }

    private TableView<Map.Entry<String, String>> createKeyValueTable(String keyHeader, String valHeader) {
        TableView<Map.Entry<String, String>> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Map.Entry<String, String>, String> colKey = new TableColumn<>(keyHeader);
        colKey.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getKey()));

        TableColumn<Map.Entry<String, String>, String> colVal = new TableColumn<>(valHeader);
        colVal.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getValue()));

        table.getColumns().addAll(colKey, colVal);
        table.setPlaceholder(new Label("Empty"));
        return table;
    }

    private TableView<Map.Entry<Integer, String>> createHeapTable() {
        TableView<Map.Entry<Integer, String>> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Map.Entry<Integer, String>, String> colAddr = new TableColumn<>("ADDRESS");
        colAddr.setCellValueFactory(cell -> new SimpleStringProperty(String.valueOf(cell.getValue().getKey())));

        TableColumn<Map.Entry<Integer, String>, String> colVal = new TableColumn<>("VALUE");
        colVal.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getValue()));

        table.getColumns().addAll(colAddr, colVal);
        table.setPlaceholder(new Label("Empty"));
        return table;
    }

    private void handleOneStep() {
        inspectorErrorLabel.setVisible(false);
        inspectorErrorLabel.setManaged(false);
        try {
            controller.oneStepForGui();
        } catch (Exception ex) {
            inspectorErrorLabel.setText("Execution error: " + ex.getMessage());
            inspectorErrorLabel.setVisible(true);
            inspectorErrorLabel.setManaged(true);
        }
        refreshInspector();
    }

    private void handleRunAll() {
        inspectorErrorLabel.setVisible(false);
        inspectorErrorLabel.setManaged(false);
        try {
            controller.allSteps();
        } catch (IOException | RuntimeException ex) {
            inspectorErrorLabel.setText("Execution error: " + ex.getMessage());
            inspectorErrorLabel.setVisible(true);
            inspectorErrorLabel.setManaged(true);
        }
        refreshInspector();
    }

    private void refreshInspector() {
        List<ProgramState> states = controller.getAllProgramStates();
        List<ProgramState> activeStates = controller.removeCompletedProgramStates(states);
        threadsBadgeLabel.setText("ACTIVE THREADS: " + activeStates.size());

        // Rebuild thread selector buttons
        threadSelectorBox.getChildren().clear();
        if (!states.isEmpty()) {
            boolean selectedStillExists = states.stream().anyMatch(s -> s.id() == selectedProgramStateId);
            if (!selectedStillExists) {
                selectedProgramStateId = states.getFirst().id();
            }
            for (ProgramState ps : states) {
                Button idBtn = new Button("ID " + ps.id() + (ps.isNotCompleted() ? "" : " (DONE)"));
                idBtn.getStyleClass().add(ps.id() == selectedProgramStateId ? "pill-btn-active" : "pill-btn");
                idBtn.setOnAction(e -> {
                    selectedProgramStateId = ps.id();
                    refreshInspector();
                });
                threadSelectorBox.getChildren().add(idBtn);
            }
        }

        ProgramState current = states.stream()
                .filter(s -> s.id() == selectedProgramStateId)
                .findFirst()
                .orElse(states.isEmpty() ? null : states.getFirst());

        if (current != null) {
            List<String> stackItems = current.executionStack().getContent().stream()
                    .map(Object::toString)
                    .toList();
            stackListView.setItems(FXCollections.observableArrayList(stackItems));
            stackCountLabel.setText(String.valueOf(stackItems.size()));

            List<Map.Entry<String, String>> symEntries = current.symbolTable().getContent().entrySet().stream()
                    .map(e -> Map.entry(e.getKey(), e.getValue().toString()))
                    .sorted(Map.Entry.comparingByKey())
                    .toList();
            symbolTableView.setItems(FXCollections.observableArrayList(symEntries));
            symbolCountLabel.setText(String.valueOf(symEntries.size()));

            List<Map.Entry<Integer, String>> heapEntries = current.heapTable().getContent().entrySet().stream()
                    .map(e -> Map.entry(e.getKey(), e.getValue().toString()))
                    .sorted(Map.Entry.comparingByKey())
                    .toList();
            heapTableView.setItems(FXCollections.observableArrayList(heapEntries));
            heapCountLabel.setText(String.valueOf(heapEntries.size()));

            List<String> outItems = current.outputList().getContent().stream()
                    .map(IValue::toString)
                    .toList();
            outputListView.setItems(FXCollections.observableArrayList(outItems));
            outputCountLabel.setText(String.valueOf(outItems.size()));

            List<String> fileItems = current.fileTable().getContent().stream()
                    .sorted()
                    .toList();
            fileTableListView.setItems(FXCollections.observableArrayList(fileItems));
            fileCountLabel.setText(String.valueOf(fileItems.size()));
        }

        boolean done = activeStates.isEmpty();
        oneStepBtn.setDisable(done);
        runAllBtn.setDisable(done);
        statusLabel.setText(done
                ? "EXECUTION COMPLETE"
                : "READY · " + activeStates.size() + " ACTIVE THREAD" + (activeStates.size() > 1 ? "S" : ""));
    }

    private void applyCss(Scene scene) {
        var url = getClass().getResource("/gui/editorial.css");
        if (url != null) {
            scene.getStylesheets().add(url.toExternalForm());
        }
    }
}
