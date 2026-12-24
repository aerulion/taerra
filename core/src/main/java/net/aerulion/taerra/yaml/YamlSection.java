package net.aerulion.taerra.yaml;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.yaml.snakeyaml.comments.CommentLine;

public class YamlSection {

  final @NotNull Map<String, Object> values = new LinkedHashMap<>();
  final @NotNull Map<String, Comments> comments = new LinkedHashMap<>();

  YamlSection() {
    super();
  }

  private static @NotNull Object stored(final @NotNull Object value) {
    if (!(value instanceof final @NotNull Map<?, ?> map)) {
      return value;
    }
    final @NotNull YamlSection section = new YamlSection();
    map.forEach((key, child) -> {
      if (child != null) {
        section.values.put(String.valueOf(key), stored(child));
      }
    });
    return section;
  }

  @Nullable
  Object fallback(final @NotNull String path) {
    return null;
  }

  private @Nullable Object find(final @NotNull String path) {
    final @Nullable Object exact = this.values.get(path);
    if (exact != null) {
      return exact;
    }
    for (int dot = path.indexOf('.'); dot >= 0; dot = path.indexOf('.', dot + 1)) {
      if (this.values.get(path.substring(0, dot)) instanceof final @NotNull YamlSection section) {
        final @Nullable Object found = section.find(path.substring(dot + 1));
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  public @Nullable Object get(final @NotNull String path) {
    final @Nullable Object value = find(path);
    return value == null ? fallback(path) : value;
  }

  public boolean contains(final @NotNull String path) {
    return get(path) != null;
  }

  public boolean isSet(final @NotNull String path) {
    return find(path) != null;
  }

  public void set(final @NotNull String path, final @Nullable Object value) {
    final int dot = this.values.containsKey(path) ? -1 : path.indexOf('.');
    if (dot < 0) {
      if (value == null) {
        this.values.remove(path);
        this.comments.remove(path);
      } else {
        this.values.put(path, stored(value));
      }
      return;
    }
    final @NotNull String parent = path.substring(0, dot);
    if (this.values.get(parent) instanceof final @NotNull YamlSection section) {
      section.set(path.substring(dot + 1), value);
    } else if (value != null) {
      final @NotNull YamlSection section = new YamlSection();
      this.values.put(parent, section);
      section.set(path.substring(dot + 1), value);
    }
  }

  public @NotNull Set<String> getKeys() {
    return Collections.unmodifiableSet(new LinkedHashSet<>(this.values.keySet()));
  }

  public @Nullable YamlSection getSection(final @NotNull String path) {
    return get(path) instanceof final @NotNull YamlSection section ? section : null;
  }

  public @Nullable String getString(final @NotNull String path) {
    return text(get(path));
  }

  public @NotNull String getString(final @NotNull String path, final @NotNull String otherwise) {
    final @Nullable String text = text(find(path));
    return text == null ? otherwise : text;
  }

  private static @Nullable String text(final @Nullable Object value) {
    return value == null || value instanceof YamlSection ? null : value.toString();
  }

  public int getInt(final @NotNull String path, final int otherwise) {
    return find(path) instanceof final @NotNull Number number ? number.intValue() : otherwise;
  }

  public int getInt(final @NotNull String path) {
    return get(path) instanceof final @NotNull Number number ? number.intValue() : 0;
  }

  public long getLong(final @NotNull String path, final long otherwise) {
    return find(path) instanceof final @NotNull Number number ? number.longValue() : otherwise;
  }

  public long getLong(final @NotNull String path) {
    return get(path) instanceof final @NotNull Number number ? number.longValue() : 0L;
  }

  public double getDouble(final @NotNull String path, final double otherwise) {
    return find(path) instanceof final @NotNull Number number ? number.doubleValue() : otherwise;
  }

  public double getDouble(final @NotNull String path) {
    return get(path) instanceof final @NotNull Number number ? number.doubleValue() : 0.0;
  }

  public boolean getBoolean(final @NotNull String path, final boolean otherwise) {
    return find(path) instanceof final @NotNull Boolean flag ? flag : otherwise;
  }

  public boolean getBoolean(final @NotNull String path) {
    return Boolean.TRUE.equals(get(path));
  }

  public @NotNull List<?> getList(final @NotNull String path) {
    return get(path) instanceof final @NotNull List<?> list ? list : List.of();
  }

  public @NotNull List<String> getStringList(final @NotNull String path) {
    final @NotNull List<String> texts = new ArrayList<>();
    for (final @Nullable Object entry : getList(path)) {
      if (entry instanceof String
          || entry instanceof Number
          || entry instanceof Boolean
          || entry instanceof Character) {
        texts.add(String.valueOf(entry));
      }
    }
    return texts;
  }

  public @NotNull List<Map<?, ?>> getMapList(final @NotNull String path) {
    final @NotNull List<Map<?, ?>> maps = new ArrayList<>();
    for (final @Nullable Object entry : getList(path)) {
      if (entry instanceof final @NotNull Map<?, ?> map) {
        maps.add(map);
      }
    }
    return maps;
  }

  record Comments(@Nullable List<CommentLine> block, @Nullable List<CommentLine> inline) {}
}
