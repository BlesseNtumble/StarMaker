package starmaker.utils.zip;

import java.io.File;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import starmaker.StarMaker;
import starmaker.utils.MakerUtils;
import starmaker.utils.json.ParseFiles;

public class ZipUtils {

	public static List<File> celestial_packs = new ArrayList<File>();

	public static void initZipFiles() {

		File zipDir = new File("resourcepacks");

		if (!zipDir.exists())
			zipDir.mkdir();

		FilenameFilter filter = (file1, name) -> name.endsWith("_celestialpack.zip");
		File[] files = zipDir.listFiles(filter);

		if (files == null)
			return;

		for (File file : files) {
			celestial_packs.add(file);
			StarMaker.info("Loaded celestialpack: " + file.getName());
		}
	}

	public static void parseCelestialFiles() {
		for (File file : celestial_packs) {
			try (ZipFile zip = new ZipFile(file)) {
				parseBiomesAndStructures(zip);
				parseSystems(zip);
				parsePlanetsAndAsteroids(zip);
				parseMoonsAndSatellites(zip);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}

	private static void parseBiomesAndStructures(ZipFile zip) throws IOException {
		Enumeration<? extends ZipEntry> entries = zip.entries();
		while (entries.hasMoreElements()) {
			ZipEntry entry = entries.nextElement();
			if (entry.isDirectory())
				continue;

			try (InputStream stream = zip.getInputStream(entry)) {
				String[] s = entry.getName().split("/");

				if (entry.getName().contains("biomes/") && entry.getName().contains(".json")) {
					ParseFiles.instance.parseBiomes(stream, s[s.length - 1].replace(".json", ""));
				}

				if (entry.getName().contains("structures/") && entry.getName().contains(".nbt")) {
					String name = s[s.length - 1].replace(".nbt", "");
					MakerUtils.templates.readTemplateFromStream(name, stream);
				}
			}
		}
	}

	private static void parseSystems(ZipFile zip) throws IOException {
		Enumeration<? extends ZipEntry> entries = zip.entries();
		while (entries.hasMoreElements()) {
			ZipEntry entry = entries.nextElement();
			if (entry.isDirectory())
				continue;

			if (entry.getName().contains("bodies/systems/") && entry.getName().contains(".json")) {
				try (InputStream stream = zip.getInputStream(entry)) {
					String[] s = entry.getName().split("/");
					ParseFiles.instance.parseSystems(stream, s[s.length - 1].replace(".json", ""));
				}
			}
		}
	}

	private static void parsePlanetsAndAsteroids(ZipFile zip) throws IOException {
		Enumeration<? extends ZipEntry> entries = zip.entries();
		while (entries.hasMoreElements()) {
			ZipEntry entry = entries.nextElement();
			if (entry.isDirectory())
				continue;

			if (entry.getName().contains(".json")) {
				String[] s = entry.getName().split("/");

				if (entry.getName().contains("bodies/planets/")) {
					try (InputStream stream = zip.getInputStream(entry)) {
						ParseFiles.instance.parsePlanets(stream, s[s.length - 1].replace(".json", ""));
					}
				}

				if (entry.getName().contains("bodies/asteroids/")) {
					try (InputStream stream = zip.getInputStream(entry)) {
						ParseFiles.instance.parseAsteroids(stream, s[s.length - 1].replace(".json", ""));
					}
				}
			}
		}
	}

	private static void parseMoonsAndSatellites(ZipFile zip) throws IOException {
		Enumeration<? extends ZipEntry> entries = zip.entries();
		while (entries.hasMoreElements()) {
			ZipEntry entry = entries.nextElement();
			if (entry.isDirectory())
				continue;

			if (entry.getName().contains(".json")) {
				String[] s = entry.getName().split("/");

				if (entry.getName().contains("bodies/moons/")) {
					try (InputStream stream = zip.getInputStream(entry)) {
						ParseFiles.instance.parseMoons(stream, s[s.length - 1].replace(".json", ""));
					}
				}

				if (entry.getName().contains("bodies/satellites/")) {
					try (InputStream stream = zip.getInputStream(entry)) {
						ParseFiles.instance.parseSatellites(stream, s[s.length - 1].replace(".json", ""));
					}
				}
			}
		}
	}
}
