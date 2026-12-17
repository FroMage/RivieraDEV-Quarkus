package rest;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import testdata.Login;
import testdata.TestData;

/**
 * The zip of the speaker photos has one entry per speaker, even when speakers have the same name.
 */
@QuarkusTest
public class SpeakerPhotosZipTest {

    @Test
    public void speakersWithTheSameNameGetTheirOwnEntry() throws Exception {
        byte[] image = TestData.png(60, 40);
        // more than two, as the third one used to get the name of the second
        for (int i = 0; i < 4; i++) {
            TestData.speaker(s -> {
                s.firstName = "Zip";
                s.lastName = "Dupe";
                s.photo = TestData.blob(image);
            });
        }

        byte[] zip = given().cookies(Login.asAdmin()).get("/Admin/speakerPhotosZip")
                .then().statusCode(200).header("Content-Type", "application/zip").extract().asByteArray();

        List<String> names = new java.util.ArrayList<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                names.add(entry.getName());
            }
        }
        Set<String> dupes = new HashSet<>();
        for (String name : names) {
            if (name.startsWith("Zip-Dupe")) {
                dupes.add(name);
            }
        }
        assertEquals(Set.of("Zip-Dupe.png", "Zip-Dupe-2.png", "Zip-Dupe-3.png", "Zip-Dupe-4.png"), dupes, names.toString());
        assertEquals(names.size(), new HashSet<>(names).size(), "Duplicate entries: " + names);
    }
}
