package com.example.moddownloader.ui;

import com.example.moddownloader.api.ApiException;
import com.example.moddownloader.model.AppSettings;
import com.example.moddownloader.model.CategoryOption;
import com.example.moddownloader.model.ContentType;
import com.example.moddownloader.model.DownloadCandidate;
import com.example.moddownloader.model.DownloadTaskInfo;
import com.example.moddownloader.model.FavoriteEntry;
import com.example.moddownloader.model.HistoryEntry;
import com.example.moddownloader.model.Loader;
import com.example.moddownloader.model.ModDetails;
import com.example.moddownloader.model.ModResult;
import com.example.moddownloader.model.ModSource;
import com.example.moddownloader.model.SearchCriteria;
import com.example.moddownloader.model.UpdateEntry;
import com.example.moddownloader.service.DownloadService;
import com.example.moddownloader.ui.AsyncImageView;
import com.example.moddownloader.service.ImageCache;
import com.example.moddownloader.service.SearchService;
import com.example.moddownloader.service.SettingsService;
import com.example.moddownloader.service.UpdateChecker;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import java.awt.Desktop;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class MainView {
    private static final List<String> COMMON_VERSIONS = List.of(
            "", "1.21.11", "1.21.10", "1.21.8", "1.21.7", "1.21.6", "1.21.5", "1.21.4",
            "1.21.1", "1.20.6", "1.20.4", "1.20.1", "1.19.4", "1.18.2", "1.16.5",
            "26.2", "26.1.2", "26.1.1", "26.1");

    private final Stage stage;
    private final SettingsService settingsService = new SettingsService();
    private final AppSettings settings = settingsService.load();
    private final SearchService searchService = new SearchService(settings::getCurseForgeApiKey);
    private final DownloadService downloadService = new DownloadService();
    private final UpdateChecker updateChecker = new UpdateChecker(searchService);
    private final ObservableList<ModResult> results = FXCollections.observableArrayList();
    private final ObservableList<DownloadTaskInfo> downloads = FXCollections.observableArrayList();
    private final ObservableList<FavoriteEntry> favorites = FXCollections.observableArrayList(settings.getFavorites());
    private final ObservableList<HistoryEntry> history = FXCollections.observableArrayList(settings.getHistory());
    private final ObservableList<UpdateEntry> updates = FXCollections.observableArrayList();
    private final TextField searchField = new TextField();
    private final ComboBox<String> versionBox = new ComboBox<>(FXCollections.observableArrayList(COMMON_VERSIONS));
    private final ComboBox<Loader> loaderBox = new ComboBox<>(FXCollections.observableArrayList(Loader.values()));
    private final ComboBox<ModSource> sourceBox = new ComboBox<>(FXCollections.observableArrayList(ModSource.values()));
    private final TextField folderField = new TextField();
    private final PasswordField curseKeyField = new PasswordField();
    private final Label statusLabel = new Label("Ready");
    private final Button searchButton = new Button("Search");
    private final ToggleRail toggleRail = new ToggleRail();
    private final Map<String, Image> iconCache = new ConcurrentHashMap<>();
    private ContentType selectedContentType = settings.getContentType();
    private CategoryOption selectedCategory = settings.getCategory();

    public MainView(Stage stage) {
        this.stage = stage;
        applySettings();
        Platform.runLater(this::runSearch);
        stage.setOnCloseRequest(event -> {
            persistQuietly();
            searchService.close();
            downloadService.close();
        });
    }

    public Parent root() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root");
        root.setTop(header());
        root.setCenter(contentTabs());
        root.setBottom(statusBar());
        return root;
    }

    private VBox header() {
        Label title = new Label("Minecraft Mod Downloader");
        title.getStyleClass().add("app-title");
        Label subtitle = new Label("Search, inspect, and download mods from Modrinth and CurseForge.");
        subtitle.getStyleClass().add("app-subtitle");
        searchField.setPromptText("Search mods");
        searchField.setOnAction(event -> runSearch());
        searchField.getStyleClass().add("search-field");

        versionBox.setEditable(true);
        versionBox.setPromptText("Version");
        loaderBox.setValue(settings.getLoader());
        sourceBox.setValue(settings.getSource());
        searchButton.setDefaultButton(true);
        searchButton.setOnAction(event -> runSearch());

        HBox filters = new HBox(10, searchField, sourceBox, versionBox, loaderBox, searchButton);
        filters.setAlignment(Pos.CENTER_LEFT);
        filters.getStyleClass().add("toolbar");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        VBox heading = new VBox(4, title, subtitle);
        VBox header = new VBox(16, heading, filters);
        header.setPadding(new Insets(24, 26, 14, 26));
        return header;
    }

    private TabPane contentTabs() {
        TabPane tabs = new TabPane();
        tabs.getTabs().add(tab("Search", searchPane()));
        tabs.getTabs().add(tab("Downloads", downloadPane()));
        tabs.getTabs().add(tab("Favorites", favoritesPane()));
        tabs.getTabs().add(tab("History", historyPane()));
        tabs.getTabs().add(tab("Updates", updatesPane()));
        tabs.getTabs().add(tab("Settings", settingsPane()));
        return tabs;
    }

    private Tab tab(String name, Parent content) {
        Tab tab = new Tab(name, content);
        tab.setClosable(false);
        return tab;
    }

    private Parent searchPane() {
        BorderPane pane = new BorderPane();
        pane.setLeft(sideRail());
        ListView<ModResult> list = new ListView<>(results);
        list.setPlaceholder(new Label("Search for a mod to get started."));
        list.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(ModResult mod, boolean empty) {
                super.updateItem(mod, empty);
                setText(null);
                setGraphic(empty || mod == null ? null : resultRow(mod));
            }
        });
        pane.setCenter(list);
        return padded(pane);
    }

    private Parent sideRail() {
        VBox contentTypes = new VBox(8);
        for (ContentType type : ContentType.values()) {
            Button button = railButton(type.toString(), selectedContentType == type);
            button.setOnAction(event -> {
                selectedContentType = type;
                persistFilters();
                runSearch();
            });
            contentTypes.getChildren().add(button);
            toggleRail.contentButtons().put(type, button);
        }

        Label categoryLabel = new Label("Categories");
        categoryLabel.getStyleClass().add("rail-heading");
        VBox categories = new VBox(8);
        for (CategoryOption category : CategoryOption.values()) {
            Button button = railButton(category.toString(), selectedCategory == category);
            button.setOnAction(event -> {
                selectedCategory = category;
                persistFilters();
                runSearch();
            });
            categories.getChildren().add(button);
            toggleRail.categoryButtons().put(category, button);
        }

        VBox rail = new VBox(16, contentTypes, categoryLabel, categories);
        rail.getStyleClass().add("side-rail");
        rail.setMinWidth(170);
        return rail;
    }

    private Button railButton(String text, boolean selected) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("rail-button");
        if (selected) {
            button.getStyleClass().add("selected");
        }
        return button;
    }

       private Parent resultRow(ModResult mod) {

    ImageView icon;

    if (!mod.iconUrl().isBlank()) {
        icon = new AsyncImageView(mod.iconUrl());
    } else {
        icon = new ImageView();
    }

    icon.setFitWidth(62);
    icon.setFitHeight(62);
    icon.getStyleClass().add("mod-icon");

    Label title = new Label(mod.title());
    title.getStyleClass().add("item-title");

    Label meta = new Label(
            mod.source() + " | " +
            mod.author() + " | " +
            compactDownloads(mod.downloads()) + " downloads"
    );
    meta.getStyleClass().add("muted");

    Label description = new Label(mod.description());
    description.setWrapText(true);
    description.setMaxWidth(500);
    description.getStyleClass().add("result-description");

    HBox tags = new HBox(
            8,
            pill(mod.source().toString()),
            pill(compactDownloads(mod.downloads()) + " downloads")
    );

    if (!mod.sourceUrl().isBlank()) {
        tags.getChildren().add(pill("Source available"));
    }

    if (looksInstalled(mod)) {
        tags.getChildren().add(pill("Installed"));
    }

    VBox text = new VBox(7, title, meta, description, tags);
    HBox.setHgrow(text, Priority.ALWAYS);

    Button favorite = iconButton("⭐", "Add to favorites");
favorite.setOnAction(event -> addFavorite(mod));

Button details = new Button("Details");
details.setOnAction(event -> showDetails(mod));

Button download = new Button("⬇ Download");
download.getStyleClass().add("primary-button");
download.setOnAction(event -> queueDownload(mod));

Button more = new Button("⋮");

ContextMenu menu = new ContextMenu();

MenuItem openItem = new MenuItem("Open project page");
openItem.setOnAction(e -> openUrl(mod.projectUrl()));

MenuItem copyItem = new MenuItem("Copy project link");
copyItem.setOnAction(e -> copyText(mod.projectUrl(), "Project link copied."));

menu.getItems().addAll(openItem, copyItem);

more.setOnAction(e ->
        menu.show(more, Side.BOTTOM, 0, 0));

HBox actions = new HBox(8, favorite, details, download, more);
actions.setAlignment(Pos.CENTER_RIGHT);
actions.setFillHeight(false);
actions.setMinWidth(Region.USE_PREF_SIZE);

    HBox row = new HBox(14, icon, text, actions);
    row.setFillHeight(true);
    row.setAlignment(Pos.CENTER_LEFT);
    row.getStyleClass().add("result-row");

    return row;
}
    private Label pill(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("pill");
        return label;
    }

    private Parent downloadPane() {
        Button openFolder = new Button("Open download folder");
        openFolder.setOnAction(event -> openSelectedFolder());
        ListView<DownloadTaskInfo> list = new ListView<>(downloads);
        list.setPlaceholder(new Label("Downloads will appear here."));
        list.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(DownloadTaskInfo item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : downloadRow(item));
            }
        });
        VBox box = new VBox(12, openFolder, list);
        VBox.setVgrow(list, Priority.ALWAYS);
        return padded(box);
    }

    private Parent downloadRow(DownloadTaskInfo item) {
        Label title = new Label();
        title.textProperty().bind(item.titleProperty());
        title.getStyleClass().add("item-title");
        Label file = new Label();
        file.textProperty().bind(item.fileNameProperty());
        file.getStyleClass().add("muted");
        Label message = new Label();
        message.textProperty().bind(Bindings.concat(item.statusProperty().asString(), " - ", item.messageProperty()));
        ProgressBar progress = new ProgressBar();
        progress.progressProperty().bind(item.progressProperty());
        progress.setMaxWidth(Double.MAX_VALUE);
        VBox box = new VBox(6, title, file, progress, message);
        box.getStyleClass().add("download-row");
        return box;
    }

    private Parent favoritesPane() {
        ListView<FavoriteEntry> list = new ListView<>(favorites);
        list.setPlaceholder(new Label("Favorite mods appear here."));
        list.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(FavoriteEntry favorite, boolean empty) {
                super.updateItem(favorite, empty);
                setText(null);
                if (empty || favorite == null) {
                    setGraphic(null);
                    return;
                }
                Label title = new Label(favorite.title());
                title.getStyleClass().add("item-title");
                Label meta = new Label(favorite.source());
                meta.getStyleClass().add("muted");
                Button open = iconButton("🌐", "Open project page");
open.setOnAction(event -> openUrl(favorite.projectUrl()));

Button download = new Button("⬇ Download");
download.getStyleClass().add("primary-button");
download.setOnAction(event -> {
    System.out.println("Clicked: " + favorite.modId());

    results.stream()
            .filter(mod -> mod.id().equals(favorite.modId()))
            .findFirst()
            .ifPresentOrElse(
                    mod -> {
                        System.out.println("Found!");
                        queueDownload(mod);
                    },
                    () -> {
                        System.out.println("Not found");
                    });
});

Button remove = iconButton("🗑", "Remove favorite");
remove.setOnAction(event -> {
    favorites.remove(favorite);
    persistQuietly();
});

Region spacer = new Region();
HBox.setHgrow(spacer, Priority.ALWAYS);

setGraphic(new HBox(
        12,
        new VBox(4, title, meta),
        spacer,
        open,
        download,
        remove
));
            }
        });
        return padded(list);
    }

    private Parent historyPane() {
        Button clear = new Button("Clear history");
        clear.setOnAction(event -> {
            history.clear();
            persistQuietly();
            statusLabel.setText("Download history cleared.");
        });
        ListView<HistoryEntry> list = new ListView<>(history);
        list.setPlaceholder(new Label("Completed downloads appear here."));
        list.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(HistoryEntry entry, boolean empty) {
                super.updateItem(entry, empty);
                setText(null);
                if (empty || entry == null) {
                    setGraphic(null);
                    return;
                }
                Label title = new Label(entry.title());
                title.getStyleClass().add("item-title");
                Label meta = new Label(entry.source() + " | " + entry.versionName() + " | " + formatInstant(entry.downloadedAt()));
                meta.getStyleClass().add("muted");
                Label file = new Label(entry.fileName() + " in " + entry.folder());
                setGraphic(new VBox(5, title, meta, file));
            }
        });
        VBox box = new VBox(12, clear, list);
        VBox.setVgrow(list, Priority.ALWAYS);
        return padded(box);
    }

    private Parent updatesPane() {
        Button check = new Button("Check installed mods");
        check.getStyleClass().add("primary-button");
        check.setOnAction(event -> runUpdateCheck());
        ListView<UpdateEntry> list = new ListView<>(updates);
        list.setPlaceholder(new Label("Run the checker to compare favorites with installed files."));
        list.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(UpdateEntry item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label title = new Label(item.title());
                title.getStyleClass().add("item-title");
                Label meta = new Label(item.source() + " | Installed: " + item.installedFile() + " | Latest: " + item.latestVersion());
                meta.getStyleClass().add("muted");
                Label message = new Label(item.message());
                setGraphic(new VBox(5, title, meta, message));
            }
        });
        VBox box = new VBox(12, check, list);
        VBox.setVgrow(list, Priority.ALWAYS);
        return padded(box);
    }

    private Parent settingsPane() {
        folderField.setEditable(false);
        TextField shaderFolderField = new TextField(settings.getShaderFolder() == null ? "" : settings.getShaderFolder());
        TextField resourcePackFolderField = new TextField(settings.getResourcePackFolder() == null ? "" : settings.getResourcePackFolder());
        shaderFolderField.setEditable(false);
        resourcePackFolderField.setEditable(false);
        Button choose = new Button("Choose folder");
        choose.setOnAction(event -> chooseFolder());
        Button open = new Button("Open folder");
        open.setOnAction(event -> openSelectedFolder());
        Button chooseShaders = new Button("Choose shaders");
        chooseShaders.setOnAction(event -> chooseSpecificFolder(shaderFolderField, ContentType.SHADERS));
        Button openShaders = new Button("Open shaders");
        openShaders.setOnAction(event -> openFolder(shaderFolderField.getText()));
        Button choosePacks = new Button("Choose packs");
        choosePacks.setOnAction(event -> chooseSpecificFolder(resourcePackFolderField, ContentType.RESOURCE_PACKS));
        Button openPacks = new Button("Open packs");
        openPacks.setOnAction(event -> openFolder(resourcePackFolderField.getText()));
        Button save = new Button("Save settings");
        save.getStyleClass().add("primary-button");
        save.setOnAction(event -> saveSettings(shaderFolderField.getText(), resourcePackFolderField.getText()));
        curseKeyField.setPromptText("CurseForge API key");

        VBox box = new VBox(14,
                fieldGroup("Mods folder", new HBox(10, folderField, choose, open)),
                fieldGroup("Shaders folder", new HBox(10, shaderFolderField, chooseShaders, openShaders)),
                fieldGroup("Resource packs folder", new HBox(10, resourcePackFolderField, choosePacks, openPacks)),
                new Separator(),
                fieldGroup("CurseForge API key", curseKeyField),
                save);
        HBox.setHgrow(folderField, Priority.ALWAYS);
        HBox.setHgrow(shaderFolderField, Priority.ALWAYS);
        HBox.setHgrow(resourcePackFolderField, Priority.ALWAYS);
        box.getStyleClass().add("settings-card");
        return padded(box);
    }

    private Parent fieldGroup(String labelText, Parent control) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        VBox group = new VBox(7, label, control);
        return group;
    }

    private Parent statusBar() {
        HBox bar = new HBox(statusLabel);
        bar.setPadding(new Insets(8, 24, 12, 24));
        bar.getStyleClass().add("status-bar");
        return bar;
    }

    private Parent padded(Parent content) {
        StackPane pane = new StackPane(content);
        pane.setPadding(new Insets(16, 24, 24, 24));
        return pane;
    }

    private void runSearch() {
        persistFilters();
        setBusy(true, "Searching...");
        searchService.search(currentCriteria())
                .whenComplete((found, throwable) -> Platform.runLater(() -> {
                    setBusy(false, throwable == null ? "Found " + found.size() + " mods." : "Search failed.");
                    if (throwable != null) {
                        showError("Search failed", rootCause(throwable).getMessage());
                    } else {
                        results.setAll(found);
                        refreshRailSelection();
                    }
                }));
    }

    private void queueDownload(ModResult mod) {
        Path folder = selectedFolder();
        if (folder == null) {
            showError("Choose a folder", "Select a download folder in Settings first.");
            return;
        }
        setBusy(true, "Preparing download...");
        CompletableFutureUtil.runAsync(() -> searchService.clientFor(mod.source()).resolveDownload(mod, currentCriteria()))
                .whenComplete((candidate, throwable) -> Platform.runLater(() -> {
                    setBusy(false, throwable == null ? "Download queued." : "Could not prepare download.");
                    if (throwable != null) {
                        showError("Download failed", rootCause(throwable).getMessage());
                    } else {
                        startDownload(candidate, folder);
                    }
                }));
    }

    private void showDetails(ModResult mod) {
        setBusy(true, "Loading details...");
        CompletableFutureUtil.runAsync(() -> searchService.clientFor(mod.source()).details(mod))
                .whenComplete((details, throwable) -> Platform.runLater(() -> {
                    setBusy(false, throwable == null ? "Details loaded." : "Could not load details.");
                    if (throwable != null) {
                        showError("Could not load details", rootCause(throwable).getMessage());
                    } else {
                        openDetailsDialog(details);
                    }
                }));
    }

    private void openDetailsDialog(ModDetails details) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(details.mod().title());
        dialog.initOwner(stage);
        dialog.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.CLOSE);
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/com/example/moddownloader/styles.css").toExternalForm());
        dialog.getDialogPane().getStyleClass().add("details-dialog");

        Label title = new Label(details.mod().title());
        title.getStyleClass().add("dialog-title");
        Label meta = new Label(details.mod().source() + " | " + details.mod().author() + " | " + compactDownloads(details.mod().downloads()) + " downloads");
        meta.getStyleClass().add("muted");
        TextArea description = new TextArea(cleanDescription(details.longDescription()));
        description.setWrapText(true);
        description.setEditable(false);
        description.getStyleClass().add("details-description");

        HBox detailTags = new HBox(8);
        detailTags.getChildren().add(pill("Versions: " + joinPreview(details.gameVersions())));
        detailTags.getChildren().add(pill("Loaders: " + joinPreview(details.loaders())));
        detailTags.getChildren().add(pill("Categories: " + joinPreview(details.categories())));

        HBox links = new HBox(8);
        if (!details.mod().projectUrl().isBlank()) {
            Button project = new Button("Project page");
            project.setOnAction(event -> openUrl(details.mod().projectUrl()));
            links.getChildren().add(project);
            Button copyProject = new Button("Copy project URL");
            copyProject.setOnAction(event -> copyText(details.mod().projectUrl(), "Project URL copied."));
            links.getChildren().add(copyProject);
        }
        if (!details.sourceUrl().isBlank()) {
            Button source = new Button("Source code");
            source.setOnAction(event -> openUrl(details.sourceUrl()));
            links.getChildren().add(source);
            Button copySource = new Button("Copy source URL");
            copySource.setOnAction(event -> copyText(details.sourceUrl(), "Source URL copied."));
            links.getChildren().add(copySource);
        }
        if (!details.issuesUrl().isBlank()) {
            Button issues = new Button("Issues");
            issues.setOnAction(event -> openUrl(details.issuesUrl()));
            links.getChildren().add(issues);
        }
        if (!details.wikiUrl().isBlank()) {
            Button wiki = new Button("Wiki");
            wiki.setOnAction(event -> openUrl(details.wikiUrl()));
            links.getChildren().add(wiki);
        }

        VBox content = new VBox(12, title, meta, detailTags, description, links);
        content.setPadding(new Insets(18));
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefSize(760, 620);
        dialog.showAndWait();
    }

    private void startDownload(DownloadCandidate candidate, Path folder) {
        DownloadTaskInfo info = new DownloadTaskInfo(candidate.mod().title(), candidate.fileName());
        downloads.add(0, info);
        downloadService.download(candidate, folder, info)
                .thenAccept(path -> Platform.runLater(() -> {
                    history.add(0, new HistoryEntry(candidate.mod().id(), candidate.mod().title(),
                            candidate.mod().source().name(), candidate.versionName(), path.getFileName().toString(),
                            folder.toString(), Instant.now()));
                    persistQuietly();
                }));
    }

    private void runUpdateCheck() {
        updates.clear();
        setBusy(true, "Checking installed mods...");
        CompletableFutureUtil.runAsync(() -> updateChecker.check(selectedFolder(), favorites, versionValue(), loaderBox.getValue()))
                .whenComplete((entries, throwable) -> Platform.runLater(() -> {
                    setBusy(false, throwable == null ? "Update check complete." : "Update check failed.");
                    if (throwable != null) {
                        showError("Update check failed", rootCause(throwable).getMessage());
                    } else {
                        updates.setAll(entries);
                    }
                }));
    }

    private void addFavorite(ModResult mod) {
        FavoriteEntry entry = new FavoriteEntry(mod.id(), mod.title(), mod.source().name(), mod.projectUrl());
        boolean exists = favorites.stream().anyMatch(favorite -> favorite.stableKey().equals(entry.stableKey()));
        if (!exists) {
            favorites.add(entry);
            favorites.sort(Comparator.comparing(FavoriteEntry::title));
            persistQuietly();
            statusLabel.setText("Added " + mod.title() + " to favorites.");
        }
    }

    private void chooseFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Choose Minecraft mods folder");
        Path current = selectedFolder();
        if (current != null && current.toFile().isDirectory()) {
            chooser.setInitialDirectory(current.toFile());
        }
        var folder = chooser.showDialog(stage);
        if (folder != null) {
            folderField.setText(folder.toPath().toString());
            saveSettings();
        }
    }

    private void saveSettings() {
        saveSettings(settings.getShaderFolder(), settings.getResourcePackFolder());
    }

    private void saveSettings(String shaderFolder, String resourcePackFolder) {
        persistFilters();
        settings.setDownloadFolder(folderField.getText());
        settings.setShaderFolder(shaderFolder);
        settings.setResourcePackFolder(resourcePackFolder);
        settings.setCurseForgeApiKey(curseKeyField.getText());
        try {
            settingsService.save(settings);
            statusLabel.setText("Settings saved to " + settingsService.settingsFile());
        } catch (Exception e) {
            showError("Could not save settings", e.getMessage());
        }
    }

    private void persistFilters() {
        settings.setMinecraftVersion(versionValue());
        settings.setLoader(loaderBox.getValue());
        settings.setSource(sourceBox.getValue());
        settings.setContentType(selectedContentType);
        settings.setCategory(selectedCategory);
    }

    private void persistQuietly() {
        settings.setFavorites(List.copyOf(favorites));
        settings.setHistory(List.copyOf(history));
        settings.setDownloadFolder(folderField.getText());
        settings.setContentType(selectedContentType);
        settings.setCategory(selectedCategory);
        settings.setCurseForgeApiKey(curseKeyField.getText());
        persistFilters();
        try {
            settingsService.save(settings);
        } catch (Exception ignored) {
            // The status bar or explicit save path reports save failures.
        }
    }

    private void applySettings() {
        versionBox.setValue(settings.getMinecraftVersion());
        loaderBox.setValue(settings.getLoader());
        sourceBox.setValue(settings.getSource());
        folderField.setText(settings.getDownloadFolder() == null ? "" : settings.getDownloadFolder());
        curseKeyField.setText(settings.getCurseForgeApiKey());
    }

    private SearchCriteria currentCriteria() {
        return new SearchCriteria(searchField.getText(), versionValue(), loaderBox.getValue(), sourceBox.getValue(),
                selectedContentType, selectedCategory, 30);
    }

    private String versionValue() {
        return versionBox.getEditor().getText() == null ? "" : versionBox.getEditor().getText().trim();
    }

    private Path selectedFolder() {
        String folder = switch (selectedContentType) {
            case MODS -> folderField.getText();
            case SHADERS -> settings.getShaderFolder();
            case RESOURCE_PACKS -> settings.getResourcePackFolder();
        };
        return folder == null || folder.isBlank() ? null : Path.of(folder);
    }

    private Button iconButton(String text, String tooltip) {
        Button button = new Button(text);
        button.getStyleClass().add("icon-button");
        button.setTooltip(new Tooltip(tooltip));
        return button;
    }

    private void setBusy(boolean busy, String message) {
        searchButton.setDisable(busy);
        statusLabel.setText(message);
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        alert.initOwner(stage);
        alert.showAndWait();
    }

    private Throwable rootCause(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }

    private void openUrl(String url) {
        if (url == null || url.isBlank()) {
            return;
        }
        try {
            Desktop.getDesktop().browse(java.net.URI.create(url));
        } catch (Exception e) {
            showError("Could not open page", e.getMessage());
        }
    }

    private void openSelectedFolder() {
        Path folder = selectedFolder();
        if (folder == null || !Files.isDirectory(folder)) {
            showError("Folder unavailable", "Choose a valid download folder first.");
            return;
        }
        try {
            Desktop.getDesktop().open(folder.toFile());
        } catch (Exception e) {
            showError("Could not open folder", e.getMessage());
        }
    }

    private void chooseSpecificFolder(TextField field, ContentType type) {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Choose " + type + " folder");
        Path current = field.getText() == null || field.getText().isBlank() ? null : Path.of(field.getText());
        if (current != null && current.toFile().isDirectory()) {
            chooser.setInitialDirectory(current.toFile());
        }
        var folder = chooser.showDialog(stage);
        if (folder != null) {
            field.setText(folder.toPath().toString());
            if (type == ContentType.SHADERS) {
                settings.setShaderFolder(field.getText());
            } else if (type == ContentType.RESOURCE_PACKS) {
                settings.setResourcePackFolder(field.getText());
            }
            persistQuietly();
        }
    }

    private void openFolder(String folder) {
        if (folder == null || folder.isBlank()) {
            showError("Folder unavailable", "Choose a valid folder first.");
            return;
        }
        Path path = Path.of(folder);
        if (!Files.isDirectory(path)) {
            showError("Folder unavailable", "Choose a valid folder first.");
            return;
        }
        try {
            Desktop.getDesktop().open(path.toFile());
        } catch (Exception e) {
            showError("Could not open folder", e.getMessage());
        }
    }

    private void copyText(String text, String message) {
        if (text == null || text.isBlank()) {
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(text);
        Clipboard.getSystemClipboard().setContent(content);
        statusLabel.setText(message);
    }

    private String compactDownloads(long downloads) {
        if (downloads >= 1_000_000) {
            return String.format("%.1fM", downloads / 1_000_000.0);
        }
        if (downloads >= 1_000) {
            return String.format("%.1fk", downloads / 1_000.0);
        }
        return Long.toString(downloads);
    }

    private String cleanDescription(String description) {
        if (description == null || description.isBlank()) {
            return "No long description was provided by the platform.";
        }
        return description.replaceAll("(?m)^#{1,6}\\s*", "").trim();
    }

    private boolean looksInstalled(ModResult mod) {
        Path folder = selectedFolder();
        if (folder == null || !Files.isDirectory(folder)) {
            return false;
        }
        String titleToken = installToken(mod.title());
        String slugToken = installToken(mod.slug());
        try (var stream = Files.list(folder)) {
            return stream
                    .map(path -> path.getFileName().toString().toLowerCase(Locale.ROOT))
                    .filter(fileName -> fileName.endsWith(".jar"))
                    .anyMatch(fileName -> (!titleToken.isBlank() && fileName.contains(titleToken))
                            || (!slugToken.isBlank() && fileName.contains(slugToken)));
        } catch (Exception e) {
            return false;
        }
    }

    private Image cachedIcon(String url) {

    return iconCache.computeIfAbsent(
            url,
            ImageCache::load
    );

    }

    private void refreshRailSelection() {
        toggleRail.contentButtons().forEach((type, button) -> setSelected(button, type == selectedContentType));
        toggleRail.categoryButtons().forEach((category, button) -> setSelected(button, category == selectedCategory));
    }

    private void setSelected(Button button, boolean selected) {
        button.getStyleClass().remove("selected");
        if (selected) {
            button.getStyleClass().add("selected");
        }
    }

    private String installToken(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
        return normalized.length() > 5 ? normalized.substring(0, 5) : normalized;
    }

    private String joinPreview(List<String> values) {
        if (values == null || values.isEmpty()) {
            return "Unknown";
        }
        return values.stream().limit(6).reduce((left, right) -> left + ", " + right).orElse("Unknown");
    }

    private String formatInstant(Instant instant) {
        return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                .withZone(ZoneId.systemDefault())
                .format(instant);
    }

    private record ToggleRail(
            Map<ContentType, Button> contentButtons,
            Map<CategoryOption, Button> categoryButtons
    ) {
        ToggleRail() {
            this(new HashMap<>(), new HashMap<>());
        }
    }
}
