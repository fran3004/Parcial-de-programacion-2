package com.elcacique.parking.ui;

import com.elcacique.parking.entities.BillingDetail;
import com.elcacique.parking.entities.DailyClosure;
import com.elcacique.parking.entities.LoadResult;
import com.elcacique.parking.entities.ParkingTicket;
import com.elcacique.parking.entities.SpotType;
import com.elcacique.parking.entities.VehicleType;
import com.elcacique.parking.exceptions.ParkingException;
import com.elcacique.parking.services.IParkingService;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.io.InputStream;
import java.net.URL;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

public class MainView {

    private static final DateTimeFormatter DATE_TIME_FMT = ParkingTicket.DATE_TIME_FORMAT;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm");
    private static final NumberFormat MONEY_FMT = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"));

    private final IParkingService parkingService;
    private final ObservableList<ParkingTicket> activeTickets = FXCollections.observableArrayList();
    private final FilteredList<ParkingTicket> filteredTickets = new FilteredList<>(activeTickets, t -> true);

    private Stage ownerStage;

    private Label carSpotsValueLabel;
    private Label carSpotsSubLabel;
    private ProgressBar carSpotsBar;
    private VBox carSpotsCard;

    private Label motoSpotsValueLabel;
    private Label motoSpotsSubLabel;
    private ProgressBar motoSpotsBar;
    private VBox motoSpotsCard;

    private Label insideCountLabel;
    private Label statusLabel;
    private Label clockLabel;

    private TableView<ParkingTicket> activeTable;
    private TextField searchField;

    private TabPane operationsTabPane;
    private Tab exitTab;

    // Controles de entrada
    private TextField entryPlateField;
    private ComboBox<VehicleType> entryTypeCombo;
    private CheckBox entryElectricCheck;
    private Label entryElectricHint;
    private CheckBox entryUseNowCheck;
    private VBox entryManualDateBox;
    private TextField entryDateTimeField;

    // Controles de salida y cobro
    private TextField exitPlateField;
    private Label exitVehicleBadge;
    private VBox exitKwhBox;
    private TextField exitKwhField;
    private CheckBox exitUseNowCheck;
    private VBox exitManualDateBox;
    private TextField exitDateTimeField;

    // Detalle de cobro
    private Label receiptHeaderLabel;
    private Label receiptTimeLabel;
    private Label receiptFractionsLabel;
    private Label receiptParkingLabel;
    private Label receiptDiscountLabel;
    private Label receiptEnergyLabel;
    private Label receiptTotalLabel;

    // Controles de anulacion y cierre
    private TextField voidPlateField;
    private CheckBox voidUseNowCheck;
    private VBox voidManualDateBox;
    private TextField voidDateTimeField;
    private DatePicker closureDatePicker;
    private Label closureSummaryLabel;

    public MainView(IParkingService parkingService) {
        this.parkingService = parkingService;
    }

    public void setOwnerStage(Stage ownerStage) {
        this.ownerStage = ownerStage;
    }

    public Parent build() {
        BorderPane root = new BorderPane();
        root.setTop(buildHeader());
        root.setCenter(buildMainContent());
        root.setBottom(buildStatusBar());

        refreshDashboard();
        startClock();
        return root;
    }

    public void showStartupWarningsIfAny() {
        LoadResult loadResult = parkingService.getInitialLoadResult();
        if (!loadResult.hasWarnings()) {
            return;
        }
        StringBuilder details = new StringBuilder();
        for (String warning : loadResult.getWarnings()) {
            details.append("• ").append(warning).append("\n");
        }
        if (loadResult.getRenamedInvalidFile() == null) {
            details.append("\nLos detalles quedaron registrados en datos/errores.log.");
        }
        showAlert(Alert.AlertType.WARNING, "Aviso al cargar datos",
                "Se encontraron novedades al leer datos/tickets.csv:", details.toString().trim());
    }

    private HBox buildHeader() {
        HBox header = new HBox(16);
        header.getStyleClass().add("header-bar");
        header.setAlignment(Pos.CENTER_LEFT);

        StackPane logoBadge = buildLogoBadge();

        VBox titleBox = new VBox(2);
        Label titleLabel = new Label("PARQUEADERO EL CACIQUE");
        titleLabel.getStyleClass().add("header-title");
        Label subtitleLabel = new Label("Control de cupos, tarifas y cierre diario · Valledupar");
        subtitleLabel.getStyleClass().add("header-subtitle");
        titleBox.getChildren().addAll(titleLabel, subtitleLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        carSpotsValueLabel = new Label("40 libres");
        carSpotsValueLabel.getStyleClass().add("kpi-value");
        carSpotsSubLabel = new Label("Ocupados: 0 / 40");
        carSpotsSubLabel.getStyleClass().add("kpi-sub");
        carSpotsBar = createKpiProgressBar();
        carSpotsCard = buildKpiCard("CARROS Y CAMIONETAS", carSpotsValueLabel, carSpotsSubLabel, carSpotsBar);

        motoSpotsValueLabel = new Label("25 libres");
        motoSpotsValueLabel.getStyleClass().add("kpi-value");
        motoSpotsSubLabel = new Label("Ocupados: 0 / 25");
        motoSpotsSubLabel.getStyleClass().add("kpi-sub");
        motoSpotsBar = createKpiProgressBar();
        motoSpotsCard = buildKpiCard("MOTOS", motoSpotsValueLabel, motoSpotsSubLabel, motoSpotsBar);

        header.getChildren().addAll(logoBadge, titleBox, spacer, carSpotsCard, motoSpotsCard);
        return header;
    }

    private StackPane buildLogoBadge() {
        StackPane container = new StackPane();
        container.setMinSize(66, 66);
        container.setMaxSize(66, 66);

        Circle borderCircle = new Circle(33);
        borderCircle.setFill(Color.WHITE);
        borderCircle.setStroke(Color.web("#C5A059"));
        borderCircle.setStrokeWidth(2.4);
        borderCircle.setEffect(new DropShadow(8, Color.rgb(0, 0, 0, 0.35)));
        container.getChildren().add(borderCircle);

        InputStream stream = getClass().getResourceAsStream("/images/logo.jpg");
        if (stream != null) {
            ImageView imageView = new ImageView(new Image(stream, 160, 160, true, true));
            imageView.setFitWidth(66);
            imageView.setFitHeight(66);
            imageView.setPreserveRatio(true);
            imageView.setSmooth(true);
            imageView.setClip(new Circle(33, 33, 30.5));
            container.getChildren().add(imageView);
        }
        return container;
    }

    private ProgressBar createKpiProgressBar() {
        ProgressBar bar = new ProgressBar(0);
        bar.getStyleClass().add("kpi-progress");
        bar.setMaxWidth(Double.MAX_VALUE);
        return bar;
    }

    private VBox buildKpiCard(String title, Label valueLabel, Label subLabel, ProgressBar bar) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("kpi-title");
        VBox card = new VBox(3, titleLabel, valueLabel, subLabel, bar);
        card.getStyleClass().add("kpi-card");
        card.setAlignment(Pos.CENTER_LEFT);
        VBox.setMargin(bar, new Insets(2, 0, 0, 0));
        return card;
    }

    private HBox buildMainContent() {
        HBox content = new HBox(16);
        content.setPadding(new Insets(14, 16, 14, 16));

        VBox leftPanel = buildActiveVehiclesPanel();
        VBox rightPanel = buildOperationsPanel();

        HBox.setHgrow(leftPanel, Priority.ALWAYS);
        rightPanel.setMinWidth(420);
        rightPanel.setPrefWidth(445);
        rightPanel.setMaxWidth(480);

        content.getChildren().addAll(leftPanel, rightPanel);
        return content;
    }

    private VBox buildActiveVehiclesPanel() {
        VBox panel = new VBox(11);
        panel.getStyleClass().add("card-panel");

        HBox topRow = new HBox(10);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label sectionTitle = new Label("Vehículos adentro");
        sectionTitle.getStyleClass().add("section-title");

        insideCountLabel = new Label("0 adentro");
        insideCountLabel.getStyleClass().add("count-pill");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        searchField = new TextField();
        searchField.setPromptText("Buscar por placa o recibo...");
        searchField.setPrefWidth(225);
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyTableFilter(newVal));

        topRow.getChildren().addAll(sectionTitle, insideCountLabel, spacer, searchField);

        activeTable = new TableView<>(filteredTickets);
        Label placeholder = new Label("No hay vehículos en el parqueadero en este momento.");
        placeholder.getStyleClass().add("table-placeholder");
        activeTable.setPlaceholder(placeholder);
        activeTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        VBox.setVgrow(activeTable, Priority.ALWAYS);

        TableColumn<ParkingTicket, String> idCol = new TableColumn<>("Recibo");
        idCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getId()));
        idCol.setPrefWidth(88);
        idCol.setCellFactory(col -> createStyledCell("cell-receipt"));

        TableColumn<ParkingTicket, String> plateCol = new TableColumn<>("Placa");
        plateCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getVehicle().getPlate()));
        plateCol.setPrefWidth(105);
        plateCol.setCellFactory(col -> createStyledCell("cell-plate"));

        TableColumn<ParkingTicket, String> typeCol = new TableColumn<>("Tipo");
        typeCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getVehicle().getVehicleType().getLabel()));
        typeCol.setPrefWidth(110);
        typeCol.setCellFactory(col -> createStyledCell("cell-center"));

        TableColumn<ParkingTicket, String> electricCol = new TableColumn<>("Eléctrico");
        electricCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getVehicle().isElectric() ? "Sí" : "No"));
        electricCol.setPrefWidth(92);
        electricCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    boolean isElectric = "Sí".equals(item);
                    Label pill = new Label(isElectric ? "⚡ Sí" : "No");
                    pill.getStyleClass().add(isElectric ? "table-pill-yes" : "table-pill-no");
                    setGraphic(pill);
                    setText(null);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        TableColumn<ParkingTicket, String> entryCol = new TableColumn<>("Ingreso");
        entryCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getEntryTime().format(DATE_TIME_FMT)));
        entryCol.setPrefWidth(145);
        entryCol.setCellFactory(col -> createStyledCell("cell-center"));

        activeTable.getColumns().addAll(java.util.List.of(idCol, plateCol, typeCol, electricCol, entryCol));

        // Clic carga placa; doble clic abre directamente la pestana de Salida y cobro
        activeTable.setRowFactory(tv -> {
            TableRow<ParkingTicket> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    ParkingTicket selected = row.getItem();
                    loadSelectedTicketIntoForms(selected);
                    if (operationsTabPane != null && exitTab != null) {
                        operationsTabPane.getSelectionModel().select(exitTab);
                    }
                }
            });
            return row;
        });

        activeTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, selected) -> {
            if (selected != null) {
                loadSelectedTicketIntoForms(selected);
            }
        });

        Label tipLabel = new Label("Consejo: clic para cargar la placa; doble clic para cobrar directo en Salida y cobro.");
        tipLabel.getStyleClass().add("hint-label");
        tipLabel.setWrapText(true);

        panel.getChildren().addAll(topRow, activeTable, tipLabel);
        return panel;
    }

    private TableCell<ParkingTicket, String> createStyledCell(String styleClass) {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove(styleClass);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    getStyleClass().add(styleClass);
                }
            }
        };
    }

    private void loadSelectedTicketIntoForms(ParkingTicket selected) {
        String plate = selected.getVehicle().getPlate();
        exitPlateField.setText(plate);
        voidPlateField.setText(plate);
        updateExitVehiclePreview(plate);
    }

    private VBox buildOperationsPanel() {
        VBox container = new VBox(8);
        container.getStyleClass().add("card-panel");

        operationsTabPane = new TabPane();
        operationsTabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(operationsTabPane, Priority.ALWAYS);

        Tab entryTab = new Tab("Entrada", wrapInScrollPane(buildEntryTab()));
        exitTab = new Tab("Salida y cobro", wrapInScrollPane(buildExitTab()));
        Tab manageTab = new Tab("Anular y cierre", wrapInScrollPane(buildVoidAndClosureTab()));

        operationsTabPane.getTabs().addAll(entryTab, exitTab, manageTab);
        container.getChildren().add(operationsTabPane);
        return container;
    }

    private ScrollPane wrapInScrollPane(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.getStyleClass().add("tab-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        return scroll;
    }

    private VBox buildEntryTab() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(8, 2, 4, 2));

        Label title = new Label("Registrar entrada de vehículo");
        title.getStyleClass().add("section-title");

        Label plateLabel = new Label("Placa");
        plateLabel.getStyleClass().add("field-label");
        entryPlateField = new TextField();
        entryPlateField.setPromptText("Carro/Camioneta: ABC-123 · Moto: ABC12D");

        Label typeLabel = new Label("Tipo de vehículo");
        typeLabel.getStyleClass().add("field-label");
        entryTypeCombo = new ComboBox<>(FXCollections.observableArrayList(VehicleType.values()));
        entryTypeCombo.setValue(VehicleType.CAR);
        entryTypeCombo.setMaxWidth(Double.MAX_VALUE);

        entryElectricCheck = new CheckBox("Vehículo con convenio eléctrico (50 % dto. y carga)");
        entryElectricCheck.setWrapText(true);
        entryElectricHint = new Label("El convenio eléctrico aplica solo para carros y motos.");
        entryElectricHint.getStyleClass().add("hint-label");
        entryElectricHint.setWrapText(true);

        entryTypeCombo.valueProperty().addListener((obs, oldVal, newType) -> updateElectricOptionForType(newType));
        updateElectricOptionForType(entryTypeCombo.getValue());

        entryUseNowCheck = new CheckBox("Usar fecha y hora actual del computador");
        entryUseNowCheck.setSelected(true);

        Label dateLabel = new Label("Fecha y hora manual (dd/MM/yyyy HH:mm)");
        dateLabel.getStyleClass().add("field-label");
        entryDateTimeField = new TextField(LocalDateTime.now().format(DATE_TIME_FMT));
        entryManualDateBox = new VBox(4, dateLabel, entryDateTimeField);
        setNodeVisible(entryManualDateBox, false);

        entryUseNowCheck.selectedProperty().addListener((obs, oldVal, useNow) -> {
            setNodeVisible(entryManualDateBox, !useNow);
            if (!useNow) {
                entryDateTimeField.setText(LocalDateTime.now().format(DATE_TIME_FMT));
                entryDateTimeField.requestFocus();
            }
        });

        Button registerButton = new Button("Registrar entrada");
        registerButton.getStyleClass().add("primary-button");
        registerButton.setMaxWidth(Double.MAX_VALUE);
        registerButton.setOnAction(e -> handleRegisterEntry());

        VBox ratesCard = buildRatesCard();

        box.getChildren().addAll(
                title,
                new VBox(4, plateLabel, entryPlateField),
                new VBox(4, typeLabel, entryTypeCombo),
                new VBox(4, entryElectricCheck, entryElectricHint),
                new Separator(),
                entryUseNowCheck,
                entryManualDateBox,
                registerButton,
                ratesCard
        );
        return box;
    }

    private VBox buildRatesCard() {
        VBox card = new VBox(4);
        card.getStyleClass().add("rates-card");

        Label title = new Label("Tarifas vigentes · fracción 15 min (10 min gratis)");
        title.getStyleClass().add("rates-card-title");

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(2);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(36);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(64);
        grid.getColumnConstraints().addAll(c1, c2);

        addRateRow(grid, 0, "Carro", "$1.200 / frac. · máx. 24 h: $25.000");
        addRateRow(grid, 1, "Camioneta", "$1.500 / frac. · máx. 24 h: $30.000");
        addRateRow(grid, 2, "Moto", "$600 / frac. · máx. 24 h: $10.000");
        addRateRow(grid, 3, "Recargo noct.", "+20 % (10:00 p. m. - 5:59 a. m.)");
        addRateRow(grid, 4, "Carga eléctrica", "$900 / kWh (máx. 80 kWh)");

        card.getChildren().addAll(title, grid);
        return card;
    }

    private void addRateRow(GridPane grid, int row, String label, String detail) {
        Label k = new Label(label + ":");
        k.getStyleClass().add("rates-card-title");
        Label v = new Label(detail);
        v.getStyleClass().add("rates-card-item");
        v.setWrapText(true);
        grid.add(k, 0, row);
        grid.add(v, 1, row);
    }

    private VBox buildExitTab() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(8, 2, 4, 2));

        Label title = new Label("Registrar salida y cobro");
        title.getStyleClass().add("section-title");

        Label plateLabel = new Label("Placa del vehículo");
        plateLabel.getStyleClass().add("field-label");
        exitPlateField = new TextField();
        exitPlateField.setPromptText("Escriba la placa o selecciónela en la tabla");
        exitPlateField.textProperty().addListener((obs, oldVal, newVal) -> updateExitVehiclePreview(newVal));

        exitVehicleBadge = new Label("Seleccione o escriba una placa activa");
        exitVehicleBadge.getStyleClass().add("badge-standard");
        exitVehicleBadge.setWrapText(true);
        exitVehicleBadge.setMaxWidth(Double.MAX_VALUE);

        Label kwhLabel = new Label("Energía cargada en batería (kWh, máx. 80)");
        kwhLabel.getStyleClass().add("field-label");
        exitKwhField = new TextField();
        exitKwhField.setPromptText("Ej: 12.5 o 12,5 (deje vacío si no cargó)");
        exitKwhBox = new VBox(4, kwhLabel, exitKwhField);
        setKwhVisible(false);

        exitUseNowCheck = new CheckBox("Usar fecha y hora actual del computador");
        exitUseNowCheck.setSelected(true);

        Label dateLabel = new Label("Fecha y hora de salida manual (dd/MM/yyyy HH:mm)");
        dateLabel.getStyleClass().add("field-label");
        exitDateTimeField = new TextField(LocalDateTime.now().format(DATE_TIME_FMT));
        exitManualDateBox = new VBox(4, dateLabel, exitDateTimeField);
        setNodeVisible(exitManualDateBox, false);

        exitUseNowCheck.selectedProperty().addListener((obs, oldVal, useNow) -> {
            setNodeVisible(exitManualDateBox, !useNow);
            if (!useNow) {
                exitDateTimeField.setText(LocalDateTime.now().format(DATE_TIME_FMT));
                exitDateTimeField.requestFocus();
            }
        });

        Button chargeButton = new Button("Cobrar y registrar salida");
        chargeButton.getStyleClass().add("gold-button");
        chargeButton.setMaxWidth(Double.MAX_VALUE);
        chargeButton.setOnAction(e -> handleRegisterExit());

        VBox receiptBox = buildReceiptBox();

        box.getChildren().addAll(
                title,
                new VBox(4, plateLabel, exitPlateField),
                exitVehicleBadge,
                exitKwhBox,
                exitUseNowCheck,
                exitManualDateBox,
                chargeButton,
                receiptBox
        );
        return box;
    }

    private VBox buildReceiptBox() {
        VBox receipt = new VBox(4);
        receipt.getStyleClass().add("receipt-box");

        receiptHeaderLabel = new Label("Detalle de la cuenta");
        receiptHeaderLabel.getStyleClass().add("receipt-title");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(2);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(48);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(52);
        c2.setHalignment(HPos.RIGHT);
        grid.getColumnConstraints().addAll(c1, c2);

        receiptTimeLabel = new Label("-");
        receiptFractionsLabel = new Label("-");
        receiptParkingLabel = new Label("$0");
        receiptDiscountLabel = new Label("$0");
        receiptEnergyLabel = new Label("$0");
        receiptTotalLabel = new Label("$0");
        receiptTotalLabel.getStyleClass().add("receipt-total");

        addReceiptRow(grid, 0, "Tiempo total:", receiptTimeLabel);
        addReceiptRow(grid, 1, "Fracciones (nocturnas):", receiptFractionsLabel);
        addReceiptRow(grid, 2, "Parqueo:", receiptParkingLabel);
        addReceiptRow(grid, 3, "Descuento eléctrico:", receiptDiscountLabel);
        addReceiptRow(grid, 4, "Energía:", receiptEnergyLabel);

        HBox totalRow = new HBox(8);
        totalRow.setAlignment(Pos.CENTER_LEFT);
        Label totalCaption = new Label("TOTAL A PAGAR:");
        totalCaption.getStyleClass().add("field-label");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        totalRow.getChildren().addAll(totalCaption, spacer, receiptTotalLabel);

        receipt.getChildren().addAll(receiptHeaderLabel, grid, new Separator(), totalRow);
        return receipt;
    }

    private void addReceiptRow(GridPane grid, int row, String labelText, Label valueLabel) {
        Label key = new Label(labelText);
        key.getStyleClass().add("receipt-key");
        valueLabel.getStyleClass().add("receipt-value");
        GridPane.setHalignment(valueLabel, HPos.RIGHT);
        grid.add(key, 0, row);
        grid.add(valueLabel, 1, row);
    }

    private VBox buildVoidAndClosureTab() {
        VBox box = new VBox(9);
        box.setPadding(new Insets(8, 2, 4, 2));

        // Seccion de anulacion
        Label voidTitle = new Label("Anular registro por error");
        voidTitle.getStyleClass().add("section-title");

        Label voidPlateLabel = new Label("Placa del vehículo activo");
        voidPlateLabel.getStyleClass().add("field-label");
        voidPlateField = new TextField();
        voidPlateField.setPromptText("Escriba la placa o selecciónela en la tabla");

        voidUseNowCheck = new CheckBox("Usar hora actual para la anulación");
        voidUseNowCheck.setSelected(true);

        Label voidDateLabel = new Label("Fecha y hora manual (dd/MM/yyyy HH:mm)");
        voidDateLabel.getStyleClass().add("field-label");
        voidDateTimeField = new TextField(LocalDateTime.now().format(DATE_TIME_FMT));
        voidManualDateBox = new VBox(4, voidDateLabel, voidDateTimeField);
        setNodeVisible(voidManualDateBox, false);

        voidUseNowCheck.selectedProperty().addListener((obs, oldVal, useNow) -> {
            setNodeVisible(voidManualDateBox, !useNow);
            if (!useNow) {
                voidDateTimeField.setText(LocalDateTime.now().format(DATE_TIME_FMT));
                voidDateTimeField.requestFocus();
            }
        });

        Button voidButton = new Button("Anular recibo");
        voidButton.getStyleClass().add("danger-button");
        voidButton.setMaxWidth(Double.MAX_VALUE);
        voidButton.setOnAction(e -> handleVoidTicket());

        // Seccion de cierre de caja
        Label closureTitle = new Label("Cierre de caja del día");
        closureTitle.getStyleClass().add("section-title");

        Label dateLabel = new Label("Fecha de salida a liquidar");
        dateLabel.getStyleClass().add("field-label");
        closureDatePicker = new DatePicker(LocalDate.now());
        closureDatePicker.setMaxWidth(Double.MAX_VALUE);
        closureDatePicker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date != null ? date.format(DATE_FMT) : "";
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.trim().isEmpty()) {
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(), DATE_FMT);
                } catch (Exception e) {
                    return null;
                }
            }
        });

        Button closureButton = new Button("Generar cierre de caja");
        closureButton.getStyleClass().add("primary-button");
        closureButton.setMaxWidth(Double.MAX_VALUE);
        closureButton.setOnAction(e -> handleGenerateClosure());

        closureSummaryLabel = new Label("Seleccione una fecha y pulse 'Generar cierre de caja'.");
        closureSummaryLabel.getStyleClass().add("receipt-box");
        closureSummaryLabel.setWrapText(true);
        closureSummaryLabel.setMaxWidth(Double.MAX_VALUE);

        box.getChildren().addAll(
                voidTitle,
                new VBox(4, voidPlateLabel, voidPlateField),
                voidUseNowCheck,
                voidManualDateBox,
                voidButton,
                new Separator(),
                closureTitle,
                new VBox(4, dateLabel, closureDatePicker),
                closureButton,
                closureSummaryLabel
        );
        return box;
    }

    private HBox buildStatusBar() {
        HBox bar = new HBox(12);
        bar.getStyleClass().add("status-bar");
        bar.setAlignment(Pos.CENTER_LEFT);

        statusLabel = new Label("Sistema listo · Datos guardados automáticamente en datos/tickets.csv");
        statusLabel.getStyleClass().add("status-text");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        clockLabel = new Label(LocalDateTime.now().format(CLOCK_FMT));
        clockLabel.getStyleClass().add("status-clock");

        bar.getChildren().addAll(statusLabel, spacer, clockLabel);
        return bar;
    }

    private void startClock() {
        Timeline clock = new Timeline(new KeyFrame(Duration.seconds(15), e ->
                clockLabel.setText(LocalDateTime.now().format(CLOCK_FMT))
        ));
        clock.setCycleCount(Animation.INDEFINITE);
        clock.play();
    }

    private void setNodeVisible(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void updateElectricOptionForType(VehicleType type) {
        boolean allowElectric = type != VehicleType.SUV;
        if (!allowElectric) {
            entryElectricCheck.setSelected(false);
        }
        entryElectricCheck.setDisable(!allowElectric);
        entryElectricHint.setText(allowElectric
                ? "Con convenio eléctrico obtiene 50 % de descuento en parqueo y puede cargar energía."
                : "La camioneta no participa en el convenio eléctrico.");
    }

    private void updateExitVehiclePreview(String plateText) {
        ParkingTicket ticket = parkingService.findActiveByPlate(plateText);
        if (ticket == null) {
            exitVehicleBadge.setText("Seleccione o escriba una placa activa");
            exitVehicleBadge.getStyleClass().setAll("badge-standard");
            setKwhVisible(false);
            return;
        }

        String typeName = ticket.getVehicle().getVehicleType().getLabel();
        if (ticket.getVehicle().isElectric()) {
            exitVehicleBadge.setText("⚡ " + ticket.getId() + " · " + typeName + " eléctrico (convenio activo)");
            exitVehicleBadge.getStyleClass().setAll("badge-electric");
            setKwhVisible(true);
        } else {
            exitVehicleBadge.setText(ticket.getId() + " · " + typeName + " convencional");
            exitVehicleBadge.getStyleClass().setAll("badge-standard");
            setKwhVisible(false);
        }
    }

    private void setKwhVisible(boolean visible) {
        setNodeVisible(exitKwhBox, visible);
        if (!visible) {
            exitKwhField.clear();
        }
    }

    private void handleRegisterEntry() {
        try {
            LocalDateTime entryTime = entryUseNowCheck.isSelected()
                    ? LocalDateTime.now()
                    : parkingService.parseDateTime(entryDateTimeField.getText());

            ParkingTicket created = parkingService.registerEntry(
                    entryPlateField.getText(),
                    entryTypeCombo.getValue(),
                    entryElectricCheck.isSelected(),
                    entryTime
            );

            entryPlateField.clear();
            entryElectricCheck.setSelected(false);
            if (!entryUseNowCheck.isSelected()) {
                entryDateTimeField.setText(LocalDateTime.now().format(DATE_TIME_FMT));
            }
            refreshDashboard();
            setStatus("Entrada registrada: " + created.getId() + " (" + created.getVehicle().getPlate() + ").", false);
        } catch (ParkingException e) {
            handleBusinessError("No se pudo registrar la entrada", e.getMessage());
        } catch (Exception e) {
            handleUnexpectedError(e);
        }
    }

    private void handleRegisterExit() {
        try {
            LocalDateTime exitTime = exitUseNowCheck.isSelected()
                    ? LocalDateTime.now()
                    : parkingService.parseDateTime(exitDateTimeField.getText());

            String kwhInput = exitKwhBox.isVisible() ? exitKwhField.getText() : "";
            BillingDetail detail = parkingService.registerExit(exitPlateField.getText(), exitTime, kwhInput);

            displayBillingDetail(detail);
            exitPlateField.clear();
            exitKwhField.clear();
            voidPlateField.clear();
            refreshDashboard();
            setStatus("Salida registrada: " + detail.getTicket().getId()
                    + " · Total cobrado: " + formatMoney(detail.getTotalAmount()), false);
        } catch (ParkingException e) {
            handleBusinessError("No se pudo registrar la salida", e.getMessage());
        } catch (Exception e) {
            handleUnexpectedError(e);
        }
    }

    private void handleVoidTicket() {
        try {
            String plateText = voidPlateField.getText();
            ParkingTicket active = parkingService.findActiveByPlate(plateText);
            if (active == null) {
                throw new ParkingException("No hay ningún vehículo adentro con la placa indicada.");
            }

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirmar anulación");
            confirm.setHeaderText("¿Anular el recibo " + active.getId() + "?");
            confirm.setContentText("Placa: " + active.getVehicle().getPlate()
                    + "\nSe liberará el cupo y no se cobrará ningún valor.");
            styleAlert(confirm);
            Optional<ButtonType> choice = confirm.showAndWait();
            if (choice.isEmpty() || choice.get() != ButtonType.OK) {
                return;
            }

            LocalDateTime voidTime = voidUseNowCheck.isSelected()
                    ? LocalDateTime.now()
                    : parkingService.parseDateTime(voidDateTimeField.getText());

            ParkingTicket voided = parkingService.voidTicket(plateText, voidTime);
            voidPlateField.clear();
            exitPlateField.clear();
            refreshDashboard();
            setStatus("Recibo anulado: " + voided.getId() + " (" + voided.getVehicle().getPlate() + ").", false);
        } catch (ParkingException e) {
            handleBusinessError("No se pudo anular el recibo", e.getMessage());
        } catch (Exception e) {
            handleUnexpectedError(e);
        }
    }

    private void handleGenerateClosure() {
        try {
            LocalDate selectedDate = closureDatePicker.getValue();
            if (selectedDate == null) {
                throw new ParkingException("Debe seleccionar una fecha válida para el cierre.");
            }

            DailyClosure closure = parkingService.generateDailyClosure(selectedDate);
            Path savedPath = parkingService.getClosureFilePath(selectedDate);

            String summary = "Cierre del " + closure.getDate().format(DATE_FMT) + "\n"
                    + "Carros: " + closure.getCarCount() + " (" + formatMoney(closure.getCarTotal()) + ")\n"
                    + "Camionetas: " + closure.getSuvCount() + " (" + formatMoney(closure.getSuvTotal()) + ")\n"
                    + "Motos: " + closure.getMotorcycleCount() + " (" + formatMoney(closure.getMotorcycleTotal()) + ")\n"
                    + "Energía (informativa): " + String.format(Locale.US, "%.1f", closure.getTotalKwh())
                    + " kWh (" + formatMoney(closure.getEnergyTotal()) + ")\n"
                    + "TOTAL: " + closure.getTotalCount() + " vehículos · " + formatMoney(closure.getGrandTotal()) + "\n"
                    + "Archivo: " + savedPath;

            closureSummaryLabel.setText(summary);
            setStatus("Cierre de caja generado en " + savedPath, false);
            showAlert(Alert.AlertType.INFORMATION, "Cierre de caja generado",
                    "Archivo guardado correctamente", summary);
        } catch (ParkingException e) {
            handleBusinessError("No se pudo generar el cierre", e.getMessage());
        } catch (Exception e) {
            handleUnexpectedError(e);
        }
    }

    private void displayBillingDetail(BillingDetail detail) {
        ParkingTicket ticket = detail.getTicket();
        receiptHeaderLabel.setText("Cuenta " + ticket.getId() + " · " + ticket.getVehicle().getPlate());

        long hours = detail.getTotalMinutes() / 60;
        long minutes = detail.getTotalMinutes() % 60;
        String timeText = hours > 0
                ? hours + " h " + minutes + " min (" + detail.getTotalMinutes() + " min)"
                : detail.getTotalMinutes() + " min";
        receiptTimeLabel.setText(timeText);

        if (detail.getTotalFractions() == 0) {
            receiptFractionsLabel.setText("0 (cortesía ≤ 10 min)");
        } else {
            receiptFractionsLabel.setText(detail.getTotalFractions()
                    + " (" + detail.getNightFractions() + " nocturnas)");
        }

        receiptParkingLabel.setText(formatMoney(detail.getBaseParkingCost()));

        boolean hasDiscount = detail.getElectricDiscount() > 0;
        receiptDiscountLabel.setText(hasDiscount
                ? "-" + formatMoney(detail.getElectricDiscount())
                : "$0");
        receiptDiscountLabel.getStyleClass().setAll(hasDiscount ? "receipt-discount" : "receipt-value");

        receiptEnergyLabel.setText(detail.getKwh() > 0.0
                ? String.format(Locale.US, "%.1f kWh (%s)", detail.getKwh(), formatMoney(detail.getEnergyCost()))
                : "$0");
        receiptTotalLabel.setText(formatMoney(detail.getTotalAmount()));
    }

    private void refreshDashboard() {
        activeTickets.setAll(parkingService.getActiveTickets());
        applyTableFilter(searchField.getText());
        int count = activeTickets.size();
        insideCountLabel.setText(count == 1 ? "1 vehículo" : count + " vehículos");

        int carFree = parkingService.getAvailableSpots(SpotType.CAR_SPOT);
        int carOccupied = parkingService.getOccupiedSpots(SpotType.CAR_SPOT);
        int carCap = SpotType.CAR_SPOT.getCapacity();
        carSpotsValueLabel.setText(carFree + " libres");
        carSpotsSubLabel.setText("Ocupados: " + carOccupied + " / " + carCap);
        carSpotsBar.setProgress((double) carOccupied / carCap);
        toggleFullStyle(carSpotsCard, carFree == 0);

        int motoFree = parkingService.getAvailableSpots(SpotType.MOTORCYCLE_SPOT);
        int motoOccupied = parkingService.getOccupiedSpots(SpotType.MOTORCYCLE_SPOT);
        int motoCap = SpotType.MOTORCYCLE_SPOT.getCapacity();
        motoSpotsValueLabel.setText(motoFree + " libres");
        motoSpotsSubLabel.setText("Ocupados: " + motoOccupied + " / " + motoCap);
        motoSpotsBar.setProgress((double) motoOccupied / motoCap);
        toggleFullStyle(motoSpotsCard, motoFree == 0);

        updateExitVehiclePreview(exitPlateField.getText());
    }

    private void toggleFullStyle(VBox card, boolean isFull) {
        if (isFull) {
            if (!card.getStyleClass().contains("kpi-full")) {
                card.getStyleClass().add("kpi-full");
            }
        } else {
            card.getStyleClass().remove("kpi-full");
        }
    }

    private void applyTableFilter(String query) {
        String text = query == null ? "" : query.trim().replace("-", "").replace(" ", "").toUpperCase(Locale.ROOT);
        filteredTickets.setPredicate(ticket -> {
            if (text.isEmpty()) {
                return true;
            }
            return ticket.getVehicle().getPlate().contains(text)
                    || ticket.getId().toUpperCase(Locale.ROOT).contains(text);
        });
    }

    private String formatMoney(long amount) {
        return "$" + MONEY_FMT.format(amount);
    }

    private void setStatus(String message, boolean error) {
        statusLabel.setText(message);
        statusLabel.getStyleClass().setAll(error ? "status-error" : "status-success");
    }

    private void handleBusinessError(String header, String message) {
        setStatus("Error: " + message, true);
        showAlert(Alert.AlertType.ERROR, "Validación", header, message);
    }

    private void handleUnexpectedError(Exception e) {
        String message = e.getMessage() != null ? e.getMessage() : "Ocurrió un error inesperado.";
        setStatus("Error inesperado: " + message, true);
        showAlert(Alert.AlertType.ERROR, "Error", "Ocurrió un inconveniente", message);
    }

    private void showAlert(Alert.AlertType type, String title, String header, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        styleAlert(alert);
        alert.showAndWait();
    }

    private void styleAlert(Alert alert) {
        URL cssUrl = getClass().getResource("/styles/theme.css");
        if (cssUrl != null) {
            alert.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }
        if (ownerStage != null && ownerStage.isShowing()) {
            alert.initOwner(ownerStage);
        }
    }
}
