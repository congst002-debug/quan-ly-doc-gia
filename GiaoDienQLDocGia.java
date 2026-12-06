package com.thuvien;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.ComboBoxTableCell;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

public class GiaoDienQLDocGia extends Application {

    private static final String[] TRANG_THAI = {"Đang hoạt động", "Tạm khóa", "Hết hạn"};

    private final DuLieuDocGia thaoTac = new DuLieuDocGia();
    private final ObservableList<DocGia> ds = FXCollections.observableArrayList();
    private final Set<String> dongMoi = new HashSet<>();

    private TableView<DocGia> bang;
    private TextField txtTimKiem;
    private Button btnLuu;

    @Override
    public void start(Stage stage) {
        txtTimKiem = new TextField();
        txtTimKiem.setPromptText("Tìm mã, họ tên, SĐT, email hoặc trạng thái...");
        HBox.setHgrow(txtTimKiem, Priority.ALWAYS);

        Button btnTim = new Button("Tìm kiếm");
        Button btnLamMoi = new Button("Làm mới");
        HBox thanhTim = new HBox(10, new Label("Tìm kiếm:"), txtTimKiem, btnTim, btnLamMoi);
        thanhTim.setAlignment(Pos.CENTER_LEFT);

        bang = new TableView<>(ds);
        bang.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        bang.getSelectionModel().setCellSelectionEnabled(true);
        bang.setEditable(false);

        TableColumn<DocGia, String> colMa = taoCot("Mã độc giả", DocGia::getMaDocGia, (dg, v) -> {
            if (!v.isEmpty() && dongMoi.remove(dg.getMaDocGia())) dongMoi.add(v);
            if (!v.isEmpty()) dg.setMaDocGia(v);
        }, String::trim);
        TableColumn<DocGia, String> colTen = taoCot("Họ tên", DocGia::getHoTen, DocGia::setHoTen, String::trim);
        TableColumn<DocGia, String> colNgaySinh = taoCot("Ngày tháng năm sinh", DocGia::getNgaySinh, DocGia::setNgaySinh, thaoTac::chuanHoaNgaySinh);
        TableColumn<DocGia, String> colSdt = taoCot("Số điện thoại", DocGia::getSoDienThoai, DocGia::setSoDienThoai, String::trim);
        TableColumn<DocGia, String> colEmail = taoCot("Email", DocGia::getEmail, DocGia::setEmail, String::trim);

        TableColumn<DocGia, String> colTrangThai = new TableColumn<>("Trạng thái");
        colTrangThai.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTrangThai()));
        colTrangThai.setCellFactory(ComboBoxTableCell.forTableColumn(TRANG_THAI));
        colTrangThai.setOnEditCommit(ev -> {
            if (ev.getNewValue() != null) ev.getRowValue().setTrangThai(ev.getNewValue());
        });

        bang.getColumns().addAll(colMa, colTen, colNgaySinh, colSdt, colEmail, colTrangThai);
        bang.setOnMouseClicked(e -> {
            TablePosition<?, ?> pos = layViTriChon();
            if (bang.isEditable() && pos != null && choPhepSua(pos.getRow(), pos.getColumn())) {
                Platform.runLater(() -> bang.edit(pos.getRow(), bang.getColumns().get(pos.getColumn())));
            }
        });

        Button btnThem = new Button("Thêm dòng mới");
        Button btnSua = new Button("Sửa");
        btnLuu = new Button("Lưu");
        btnLuu.setDisable(true);
        Button btnXoa = new Button("Xóa");
        HBox hangNut = new HBox(10, btnThem, btnSua, btnLuu, btnXoa);
        hangNut.setAlignment(Pos.CENTER_LEFT);

        btnThem.setOnAction(e -> {
            String ma = taoMaMoi();
            dongMoi.add(ma);
            ds.add(new DocGia(ma, "", "", "", "", TRANG_THAI[0]));
            moSua(ds.size() - 1, 1);
        });

        btnSua.setOnAction(e -> {
            TablePosition<?, ?> pos = layViTriChon();
            if (pos == null) {
                canhBao("Hãy chọn ô (hàng và cột) cần sửa.");
                return;
            }
            if (!choPhepSua(pos.getRow(), pos.getColumn())) {
                canhBao("Không sửa mã của độc giả đã có sẵn.");
                return;
            }
            moSua(pos.getRow(), pos.getColumn());
        });

        btnLuu.setOnAction(e -> {
            bang.requestFocus();
            Platform.runLater(this::luuTatCa);
        });

        btnTim.setOnAction(e -> {
            String q = txtTimKiem.getText();
            ds.setAll(q == null || q.isBlank() ? thaoTac.layDanhSach("") : thaoTac.layDanhSach(q));
        });

        btnLamMoi.setOnAction(e -> {
            txtTimKiem.clear();
            taiLai();
        });

        btnXoa.setOnAction(e -> xoaDongDangChon());

        VBox root = new VBox(12, thanhTim, bang, hangNut);
        root.setPadding(new Insets(14));
        VBox.setVgrow(bang, Priority.ALWAYS);
        taiLai();

        stage.setTitle("Quản lý độc giả - Thành viên 4");
        stage.setScene(new Scene(root, 960, 540));
        stage.show();
    }

    private TableColumn<DocGia, String> taoCot(String title, Function<DocGia, String> getter, BiConsumer<DocGia, String> setter, UnaryOperator<String> boLoc) {
        TableColumn<DocGia, String> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> new SimpleStringProperty(getter.apply(c.getValue())));
        col.setCellFactory(c -> new TableCell<>() {
            private final TextField tf = new TextField();

            {
                tf.setOnKeyPressed(ev -> {
                    if (ev.getCode() == KeyCode.ENTER) {
                        chot(tf.getText());
                        bang.requestFocus();
                        ev.consume();
                    } else if (ev.getCode() == KeyCode.ESCAPE) {
                        cancelEdit();
                        ev.consume();
                    }
                });
                tf.focusedProperty().addListener((obs, oldV, newV) -> {
                    if (oldV && !newV) chot(tf.getText());
                });
            }

            private void chot(String rawVal) {
                String raw = rawVal == null ? "" : rawVal.trim();
                String val = raw.isEmpty() ? "" : boLoc.apply(raw);
                DocGia dg = getTableRow() != null ? getTableRow().getItem() : null;
                if (dg != null) setter.accept(dg, val);
                if (isEditing()) commitEdit(val);
                setText(val);
                setGraphic(null);
            }

            @Override
            public void startEdit() {
                if (!bang.isEditable()) return;
                DocGia dg = getTableRow() != null ? getTableRow().getItem() : null;
                super.startEdit();
                tf.setText(dg != null && getter.apply(dg) != null ? getter.apply(dg) : "");
                setText(null);
                setGraphic(tf);
                Platform.runLater(() -> {
                    tf.requestFocus();
                    tf.selectAll();
                });
            }

            @Override
            public void cancelEdit() {
                super.cancelEdit();
                DocGia dg = getTableRow() != null ? getTableRow().getItem() : null;
                setText(dg != null ? getter.apply(dg) : getItem());
                setGraphic(null);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                    setGraphic(null);
                } else if (isEditing()) {
                    setText(null);
                    setGraphic(tf);
                } else {
                    DocGia dg = getTableRow() != null ? getTableRow().getItem() : null;
                    setText(dg != null ? getter.apply(dg) : item);
                    setGraphic(null);
                }
            }
        });
        return col;
    }

    private boolean choPhepSua(int row, int col) {
        return col != 0 || dongMoi.contains(ds.get(row).getMaDocGia());
    }

    private void moSua(int row, int col) {
        bang.setEditable(true);
        btnLuu.setDisable(false);
        bang.getSelectionModel().clearSelection();
        bang.getSelectionModel().select(row, bang.getColumns().get(col));
        bang.scrollTo(row);
        Platform.runLater(() -> bang.edit(row, bang.getColumns().get(col)));
    }

    private void luuTatCa() {
        for (DocGia dg : ds) {
            String ma = dg.getMaDocGia() == null ? "" : dg.getMaDocGia().trim();
            String ten = dg.getHoTen() == null ? "" : dg.getHoTen().trim();
            if (ma.isEmpty() || ten.isEmpty()) {
                canhBao("Mã độc giả và Họ tên không được để trống.");
                return;
            }
            boolean ok = dongMoi.contains(ma) ? thaoTac.themDocGia(dg) : thaoTac.capNhatDocGia(dg);
            if (!ok) {
                canhBao("Lưu thất bại (" + ma + "): " + thaoTac.getLoiCuoi());
                return;
            }
        }
        taiLai();
        new Alert(Alert.AlertType.INFORMATION, "Đã lưu toàn bộ thay đổi.", ButtonType.OK).showAndWait();
    }

    private void xoaDongDangChon() {
        TablePosition<?, ?> pos = layViTriChon();
        if (pos == null) {
            canhBao("Hãy chọn một dòng để xóa.");
            return;
        }
        DocGia chon = ds.get(pos.getRow());
        if (dongMoi.remove(chon.getMaDocGia())) {
            ds.remove(chon);
            return;
        }
        new Alert(Alert.AlertType.CONFIRMATION, "Xóa " + chon.getMaDocGia() + "?", ButtonType.YES, ButtonType.NO)
                .showAndWait()
                .filter(r -> r == ButtonType.YES)
                .ifPresent(r -> {
                    if (thaoTac.xoaDocGia(chon.getMaDocGia())) taiLai();
                    else canhBao("Xóa thất bại: " + thaoTac.getLoiCuoi());
                });
    }

    private String taoMaMoi() {
        int max = 0;
        for (DocGia dg : thaoTac.layDanhSach("")) max = Math.max(max, tachSoMa(dg.getMaDocGia()));
        for (DocGia dg : ds) max = Math.max(max, tachSoMa(dg.getMaDocGia()));
        return String.format("DG%03d", max + 1);
    }

    private int tachSoMa(String ma) {
        if (ma != null && ma.startsWith("DG")) {
            try {
                return Integer.parseInt(ma.substring(2).trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return 0;
    }

    private TablePosition<?, ?> layViTriChon() {
        TablePosition<?, ?> pos = bang.getSelectionModel().getSelectedCells().stream().findFirst().orElse(null);
        return (pos != null && pos.getRow() >= 0 && pos.getRow() < ds.size() && pos.getColumn() >= 0) ? pos : null;
    }

    private void taiLai() {
        bang.setEditable(false);
        btnLuu.setDisable(true);
        dongMoi.clear();
        ds.setAll(thaoTac.layDanhSach(""));
    }

    private void canhBao(String msg) {
        new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK).showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}