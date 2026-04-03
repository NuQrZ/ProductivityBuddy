module rs.raf.productivtybuddy {
    requires javafx.controls;
    requires com.github.oshi;
    requires atlantafx.base;
    requires com.google.gson;

    opens rs.raf.productivtybuddy.model to com.google.gson;
    exports rs.raf.productivtybuddy;
}