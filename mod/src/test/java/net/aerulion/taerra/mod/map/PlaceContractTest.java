package net.aerulion.taerra.mod.map;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.aerulion.taerra.mod.Contracts;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

class PlaceContractTest {

  @TestFactory
  List<DynamicTest> waypointPositions() {
    final List<DynamicTest> tests = new ArrayList<>();
    for (final JsonElement element : Contracts.read("waypoint-positions").getAsJsonArray()) {
      final JsonObject entry = element.getAsJsonObject();
      tests.add(
          DynamicTest.dynamicTest(
              entry.get("name").getAsString(),
              () ->
                  assertEquals(
                      new Gson().fromJson(entry.get("position"), Place.class),
                      Place.parse(
                          entry.get("x").getAsString(),
                          entry.get("y").getAsString(),
                          entry.get("z").getAsString()))));
    }
    return tests;
  }
}
