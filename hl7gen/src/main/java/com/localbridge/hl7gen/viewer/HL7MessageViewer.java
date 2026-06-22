package com.localbridge.hl7gen.viewer;

import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.text.*;

import java.util.List;

/**
 * A rich JavaFX component that renders an HL7 v2.x message with two views:
 *  - Editor View: A text-editor style display of the raw HL7 message
 *  - Detail View: Color-coded segments with hoverable fields and definitions
 */
public class HL7MessageViewer extends BorderPane {

    // ── View mode ────────────────────────────────────────────────────────────
    private enum ViewMode { EDITOR, DETAIL }
    private ViewMode currentMode = ViewMode.EDITOR;

    // ── Shared components ────────────────────────────────────────────────────
    private final ToggleButton viewToggle;
    private final StackPane    contentStack;
    private final Label        placeholderLabel;

    // ── Editor view components ───────────────────────────────────────────────
    private final TextArea     editorArea;

    // ── Detail view components ───────────────────────────────────────────────
    private final BorderPane   detailView;
    private final ScrollPane   segmentScrollPane;
    private final VBox         segmentBox;
    private final VBox         detailPanel;
    private final Label        detailTitle;
    private final Label        detailType;
    private final Label        detailOpt;
    private final TextArea     detailDesc;

    private HL7Parser.ParsedMessage currentMessage;
    private String currentRawMessage;

    public HL7MessageViewer() {
        getStyleClass().add("hl7-viewer");

        // ── View toggle button ───────────────────────────────────────────────
        viewToggle = new ToggleButton("Detail View");
        viewToggle.setStyle(
            "-fx-background-color: #313244; -fx-text-fill: #cdd6f4; " +
            "-fx-font-size: 11px; -fx-padding: 4 12; -fx-background-radius: 4;");
        viewToggle.setOnAction(e -> toggleView());

        HBox toolbar = new HBox(8);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setStyle("-fx-padding: 6 12; -fx-background-color: #181926; " +
                         "-fx-border-color: #313244; -fx-border-width: 0 0 1 0;");

        Label viewLabel = new Label("View:");
        viewLabel.setStyle("-fx-text-fill: #6c7086; -fx-font-size: 11px;");

        toolbar.getChildren().addAll(viewLabel, viewToggle);

        // ── Placeholder ──────────────────────────────────────────────────────
        placeholderLabel = new Label("Select a message to view");
        placeholderLabel.setStyle("-fx-text-fill: #6c7086; -fx-font-size: 13px; -fx-padding: 24;");

        // ── Editor view ──────────────────────────────────────────────────────
        editorArea = new TextArea();
        editorArea.setEditable(false);
        editorArea.setWrapText(false);
        editorArea.setStyle(
            "-fx-font-family: 'DejaVu Sans Mono', 'Consolas', monospace; " +
            "-fx-font-size: 13px; " +
            "-fx-control-inner-background: #11111b; " +
            "-fx-background-color: #11111b; " +
            "-fx-text-fill: #cdd6f4; " +
            "-fx-highlight-fill: #45475a; " +
            "-fx-highlight-text-fill: #cdd6f4;");

        // ── Detail view ──────────────────────────────────────────────────────
        segmentBox = new VBox(2);
        segmentBox.setStyle("-fx-padding: 12 16 12 16; -fx-background-color: #11111b;");

        segmentScrollPane = new ScrollPane(segmentBox);
        segmentScrollPane.setFitToWidth(true);
        segmentScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        segmentScrollPane.setStyle("-fx-background-color: #11111b; -fx-background: #11111b;");

        // Detail panel (bottom of detail view)
        detailTitle = new Label("Field Detail");
        detailTitle.setStyle("-fx-text-fill: #cdd6f4; -fx-font-size: 14px; " +
                             "-fx-font-weight: bold; -fx-padding: 10 16 4 16;");

        detailType = new Label();
        detailType.setStyle("-fx-text-fill: #89b4fa; -fx-font-size: 11px; -fx-padding: 0 16 0 16;");

        detailOpt = new Label();
        detailOpt.setStyle("-fx-text-fill: #a6adc8; -fx-font-size: 11px; -fx-padding: 0 16 2 16;");

        detailDesc = new TextArea();
        detailDesc.setEditable(false);
        detailDesc.setWrapText(true);
        detailDesc.setPrefRowCount(5);
        detailDesc.setStyle(
            "-fx-control-inner-background: #181926; -fx-background-color: #181926;" +
            "-fx-text-fill: #cdd6f4; -fx-font-size: 12px; -fx-border-color: transparent;" +
            "-fx-padding: 8 16 8 16;");

        detailPanel = new VBox(0, detailTitle, detailType, detailOpt, detailDesc);
        detailPanel.setStyle("-fx-background-color: #181926; -fx-border-color: #313244; " +
                             "-fx-border-width: 1 0 0 0;");
        detailPanel.setPrefHeight(140);
        detailPanel.setMinHeight(100);

        detailView = new BorderPane();
        detailView.setCenter(segmentScrollPane);
        detailView.setBottom(detailPanel);

        // ── Content stack (switches between views) ───────────────────────────
        contentStack = new StackPane();
        contentStack.setStyle("-fx-background-color: #11111b;");
        contentStack.getChildren().addAll(editorArea, detailView);

        // ── Layout ───────────────────────────────────────────────────────────
        setTop(toolbar);
        setCenter(contentStack);
        setStyle("-fx-background-color: #11111b;");

        showEditorView();
        showPlaceholder();
    }

    // ── Public API ───────────────────────────────────────────────────────────

    public void displayMessage(String rawMessage) {
        if (rawMessage == null || rawMessage.isBlank()) {
            showPlaceholder();
            return;
        }
        currentRawMessage = rawMessage;
        currentMessage = HL7Parser.parse(rawMessage);

        // Update editor view
        String displayText = rawMessage.replace("\r", "\n").replaceAll("\n+$", "");
        editorArea.setText(displayText);

        // Update detail view
        renderDetailView();

        // Show appropriate view
        if (currentMode == ViewMode.EDITOR) {
            showEditorView();
        } else {
            showDetailView();
        }
    }

    public void clear() {
        currentMessage = null;
        currentRawMessage = null;
        editorArea.clear();
        segmentBox.getChildren().clear();
        clearDetail();
        showPlaceholder();
    }

    // ── View switching ───────────────────────────────────────────────────────

    private void toggleView() {
        if (viewToggle.isSelected()) {
            currentMode = ViewMode.DETAIL;
            viewToggle.setText("Editor View");
            viewToggle.setStyle(
                "-fx-background-color: #89b4fa; -fx-text-fill: #11111b; " +
                "-fx-font-size: 11px; -fx-padding: 4 12; -fx-background-radius: 4;");
            showDetailView();
        } else {
            currentMode = ViewMode.EDITOR;
            viewToggle.setText("Detail View");
            viewToggle.setStyle(
                "-fx-background-color: #313244; -fx-text-fill: #cdd6f4; " +
                "-fx-font-size: 11px; -fx-padding: 4 12; -fx-background-radius: 4;");
            showEditorView();
        }
    }

    private void showEditorView() {
        editorArea.setVisible(true);
        editorArea.setManaged(true);
        detailView.setVisible(false);
        detailView.setManaged(false);
    }

    private void showDetailView() {
        editorArea.setVisible(false);
        editorArea.setManaged(false);
        detailView.setVisible(true);
        detailView.setManaged(true);
    }

    private void showPlaceholder() {
        editorArea.setText("");
        editorArea.setPromptText("Select a message to view");
        segmentBox.getChildren().clear();
        segmentBox.getChildren().add(placeholderLabel);
    }

    // ── Detail view rendering ────────────────────────────────────────────────

    private void renderDetailView() {
        segmentBox.getChildren().clear();

        if (currentMessage == null || currentMessage.getSegments().isEmpty()) {
            segmentBox.getChildren().add(placeholderLabel);
            return;
        }

        for (int segIdx = 0; segIdx < currentMessage.getSegments().size(); segIdx++) {
            HL7Parser.ParsedSegment seg = currentMessage.getSegments().get(segIdx);
            segmentBox.getChildren().add(buildSegmentRow(seg, segIdx));
        }
    }

    private VBox buildSegmentRow(HL7Parser.ParsedSegment seg, int segmentIndex) {
        HL7SegmentDef def = seg.getDef();

        // ── Segment header line ──────────────────────────────────────────────
        HBox header = new HBox(10);
        header.setPadding(new Insets(5, 8, 3, 8));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add(def.categoryStyleClass() + "-header");

        Label segIdLabel = new Label(seg.getId());
        segIdLabel.setStyle("-fx-font-family: 'DejaVu Sans Mono'; -fx-font-size: 13px;" +
                            "-fx-font-weight: bold; -fx-min-width: 40px;");
        segIdLabel.getStyleClass().add(def.categoryStyleClass() + "-id");

        Label segNameLabel = new Label(def.getName());
        segNameLabel.setStyle("-fx-font-size: 11px; -fx-opacity: 0.8;");
        segNameLabel.getStyleClass().add(def.categoryStyleClass() + "-name");

        Tooltip segTooltip = new Tooltip(def.getDescription());
        segTooltip.setMaxWidth(400);
        segTooltip.setWrapText(true);
        Tooltip.install(header, segTooltip);

        header.getChildren().addAll(segIdLabel, segNameLabel);

        // ── Fields flow ──────────────────────────────────────────────────────
        FlowPane fieldFlow = new FlowPane();
        fieldFlow.setPadding(new Insets(3, 8, 6, 48));
        fieldFlow.setHgap(0);
        fieldFlow.setVgap(2);
        fieldFlow.getStyleClass().add("hl7-field-flow");

        List<HL7Parser.ParsedField> fields = seg.getFields();
        for (int i = 0; i < fields.size(); i++) {
            HL7Parser.ParsedField field = fields.get(i);

            // Pipe separator
            if (i > 0 || "MSH".equals(seg.getId())) {
                Label pipe = new Label("|");
                pipe.setStyle("-fx-text-fill: #45475a; -fx-font-family: 'DejaVu Sans Mono';" +
                              "-fx-font-size: 12px; -fx-padding: 1 0;");
                fieldFlow.getChildren().add(pipe);
            }

            // Field value label
            fieldFlow.getChildren().add(buildFieldLabel(field, def, seg.getId(), segmentIndex));
        }

        // Trailing pipe if there were any fields
        if (!fields.isEmpty()) {
            Label pipe = new Label("|");
            pipe.setStyle("-fx-text-fill: #313244; -fx-font-family: 'DejaVu Sans Mono';" +
                          "-fx-font-size: 12px; -fx-padding: 1 0;");
            fieldFlow.getChildren().add(pipe);
        }

        VBox row = new VBox(0, header, fieldFlow);
        row.setStyle("-fx-border-color: #1e2030; -fx-border-width: 0 0 1 0; " +
                     "-fx-background-color: transparent;");
        return row;
    }

    private Label buildFieldLabel(HL7Parser.ParsedField parsedField, HL7SegmentDef segDef,
                                   String segmentId, int segmentIndex) {
        HL7FieldDef fieldDef = segDef.getField(parsedField.getPosition());
        String value         = parsedField.getRawValue();
        boolean empty        = parsedField.isEmpty();

        String displayText = empty ? "·" : value;
        Label label = new Label(displayText);

        // Base styling
        String baseStyle = "-fx-font-family: 'DejaVu Sans Mono';" +
            "-fx-font-size: 12px;" +
            "-fx-padding: 1 2;";
        baseStyle += (empty ? "-fx-text-fill: #313244;" : "-fx-text-fill: #cdd6f4;");

        label.setStyle(baseStyle);
        label.getStyleClass().add("hl7-field");
        if (!empty) label.getStyleClass().add(segDef.categoryStyleClass() + "-field");

        // Tooltip
        String tooltipText = buildTooltipText(parsedField, fieldDef);
        Tooltip tooltip = new Tooltip(tooltipText);
        tooltip.setMaxWidth(360);
        tooltip.setWrapText(true);
        tooltip.setShowDelay(javafx.util.Duration.millis(200));
        tooltip.setStyle("-fx-font-family: 'DejaVu Sans'; -fx-font-size: 12px;");
        Tooltip.install(label, tooltip);

        // Click → populate detail panel
        label.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                showFieldDetail(parsedField, fieldDef, value);
            }
        });

        // Hover highlight
        label.setOnMouseEntered(e ->
            label.setStyle(label.getStyle() +
                "-fx-background-color: #2a3b5c; -fx-background-radius: 3;"));
        label.setOnMouseExited(e ->
            label.setStyle(label.getStyle().replace(
                "-fx-background-color: #2a3b5c; -fx-background-radius: 3;", "")));

        return label;
    }

    private String buildTooltipText(HL7Parser.ParsedField parsedField, HL7FieldDef fieldDef) {
        StringBuilder sb = new StringBuilder();
        sb.append(parsedField.label());
        if (fieldDef != null) {
            sb.append(": ").append(fieldDef.getName());
            sb.append("\nType: ").append(fieldDef.getDataType());
            sb.append("  |  ").append(fieldDef.optionalityLabel());
            sb.append("\n\n").append(fieldDef.getDescription());
        } else {
            sb.append("\n(No definition available for this field position)");
        }
        if (!parsedField.isEmpty()) {
            sb.append("\n\nValue: ").append(parsedField.getRawValue());
        }
        return sb.toString();
    }

    private void showFieldDetail(HL7Parser.ParsedField parsedField,
                                  HL7FieldDef fieldDef, String value) {
        if (fieldDef != null) {
            detailTitle.setText(parsedField.label() + ": " + fieldDef.getName());
            detailType.setText("Data Type: " + fieldDef.getDataType() +
                (fieldDef.getTable().isEmpty() ? "" : "  ·  Table: " + fieldDef.getTable()));
            detailOpt.setText("Optionality: " + fieldDef.optionalityLabel() +
                (value.isEmpty() ? "" : "  ·  Value: " + value));
            detailDesc.setText(fieldDef.getDescription());
        } else {
            detailTitle.setText(parsedField.label() + ": (No definition)");
            detailType.setText("Field position not defined in HL7 v2.x standard reference");
            detailOpt.setText("Value: " + (value.isEmpty() ? "(empty)" : value));
            detailDesc.setText("This field position is not defined in the loaded definition set, " +
                "or may be specific to a particular HL7 implementation guide.");
        }
    }

    private void clearDetail() {
        detailTitle.setText("Field Detail");
        detailType.setText("");
        detailOpt.setText("");
        detailDesc.setText("");
    }
}
