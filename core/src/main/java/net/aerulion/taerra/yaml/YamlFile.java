package net.aerulion.taerra.yaml;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.aerulion.taerra.util.AtomicFiles;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.comments.CommentLine;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.nodes.AnchorNode;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.representer.Representer;

public final class YamlFile extends YamlSection {

  private static final @NotNull Logger LOGGER = Logger.getLogger(YamlFile.class.getName());

  private @Nullable YamlFile defaults;
  private @Nullable List<CommentLine> header;
  private @Nullable List<CommentLine> footer;

  public YamlFile() {
    super();
  }

  public static @NotNull YamlFile load(final @NotNull File file) {
    if (!file.exists()) {
      return new YamlFile();
    }
    try {
      return parse(Files.readString(file.toPath(), StandardCharsets.UTF_8));
    } catch (final IOException | YAMLException e) {
      LOGGER.log(Level.SEVERE, "Failed to read " + file, e);
      keepBroken(file);
      return new YamlFile();
    }
  }

  private static void keepBroken(final @NotNull File file) {
    final @NotNull Path kept = file.toPath().resolveSibling(file.getName() + ".broken");
    try {
      Files.copy(file.toPath(), kept, StandardCopyOption.REPLACE_EXISTING);
      LOGGER.severe("Kept its content in " + kept + ", since the next save overwrites it");
    } catch (final IOException e) {
      LOGGER.log(Level.SEVERE, "Failed to keep its content in " + kept, e);
    }
  }

  public static @NotNull YamlFile load(final @NotNull File file, final @NotNull String shipped) {
    if (!file.exists()) {
      try {
        AtomicFiles.write(file, shipped.getBytes(StandardCharsets.UTF_8));
      } catch (final IOException e) {
        LOGGER.log(Level.SEVERE, "Failed to write " + file, e);
      }
    }
    final @NotNull YamlFile loaded = load(file);
    loaded.defaults = parse(shipped);
    return loaded;
  }

  public static @NotNull YamlFile parse(final @NotNull String text) {
    final @NotNull YamlFile file = new YamlFile();
    final @NotNull LoaderOptions options = loaderOptions();
    final @Nullable Node root =
        new Yaml(
                new SafeConstructor(options),
                new Representer(dumperOptions()),
                dumperOptions(),
                options)
            .compose(new StringReader(text));
    if (root == null) {
      return file;
    }
    file.header = root.getBlockComments();
    file.footer = root.getEndComments();
    if (root instanceof final @NotNull MappingNode mapping) {
      new Reader(options).read(mapping, file);
    } else if (!Tag.NULL.equals(root.getTag())) {
      throw new YAMLException("The file is not a map of settings");
    }
    return file;
  }

  private static @NotNull LoaderOptions loaderOptions() {
    final @NotNull LoaderOptions options = new LoaderOptions();
    options.setMaxAliasesForCollections(Integer.MAX_VALUE);
    options.setCodePointLimit(Integer.MAX_VALUE);
    options.setProcessComments(true);
    return options;
  }

  private static @NotNull DumperOptions dumperOptions() {
    final @NotNull DumperOptions options = new DumperOptions();
    options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
    options.setProcessComments(true);
    return options;
  }

  @Override
  @Nullable
  Object fallback(final @NotNull String path) {
    return this.defaults == null ? null : this.defaults.get(path);
  }

  public void save(final @NotNull File file) throws IOException {
    AtomicFiles.write(file, saveToString().getBytes(StandardCharsets.UTF_8));
  }

  public @NotNull String saveToString() {
    if (this.values.isEmpty() && this.header == null && this.footer == null) {
      return "";
    }
    final @NotNull DumperOptions options = dumperOptions();
    final @NotNull Representer representer = new Representer(options);
    representer.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
    final @NotNull MappingNode root = node(this, representer);
    root.setBlockComments(this.header);
    root.setEndComments(this.footer);
    final @NotNull StringWriter text = new StringWriter();
    new Yaml(new SafeConstructor(loaderOptions()), representer, options).serialize(root, text);
    return text.toString();
  }

  private static @NotNull MappingNode node(
      final @NotNull YamlSection section, final @NotNull Representer representer) {
    final @NotNull List<NodeTuple> tuples = new ArrayList<>();
    for (final Map.@NotNull Entry<String, Object> entry : section.values.entrySet()) {
      final @NotNull Node key = representer.represent(entry.getKey());
      final @NotNull Node value =
          entry.getValue() instanceof final @NotNull YamlSection child
              ? node(child, representer)
              : representer.represent(entry.getValue());
      final @Nullable Comments comments = section.comments.get(entry.getKey());
      if (comments != null) {
        key.setBlockComments(comments.block());
        (value instanceof ScalarNode ? value : key).setInLineComments(comments.inline());
      }
      tuples.add(new NodeTuple(key, value));
    }
    return new MappingNode(Tag.MAP, tuples, DumperOptions.FlowStyle.BLOCK);
  }

  private static final class Reader extends SafeConstructor {

    private Reader(final @NotNull LoaderOptions options) {
      super(options);
    }

    private void read(final @NotNull MappingNode mapping, final @NotNull YamlSection into) {
      flattenMapping(mapping);
      for (final @NotNull NodeTuple tuple : mapping.getValue()) {
        final @NotNull Node keyNode = tuple.getKeyNode();
        final @NotNull String key = String.valueOf(constructObject(keyNode));
        @NotNull Node valueNode = tuple.getValueNode();
        while (valueNode instanceof final @NotNull AnchorNode anchor) {
          valueNode = anchor.getRealNode();
        }
        if (valueNode instanceof final @NotNull MappingNode child) {
          final @NotNull YamlSection section = new YamlSection();
          read(child, section);
          into.values.put(key, section);
        } else {
          final @Nullable Object value = constructObject(valueNode);
          if (value == null) {
            into.values.remove(key);
            continue;
          }
          into.values.put(key, value);
        }
        into.comments.put(
            key,
            new Comments(
                keyNode.getBlockComments(),
                valueNode instanceof ScalarNode
                    ? valueNode.getInLineComments()
                    : keyNode.getInLineComments()));
      }
    }
  }
}
