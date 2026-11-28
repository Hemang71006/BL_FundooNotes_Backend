package com.fundoonotes.batch;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

import org.springframework.stereotype.Component;

/*
 * Project Name : Fundoo Notes Backend
 * Description  : Validates uploaded XLSX containers without loading workbook data into memory.
 * Author       : Hemang
 * Date         : 28-11-2026
 */
@Component
public class ExcelUploadValidator {

    private static final int MAX_METADATA_BYTES = 64 * 1024;
    private static final String CONTENT_TYPES_ENTRY = "[Content_Types].xml";
    private static final String WORKBOOK_ENTRY = "xl/workbook.xml";
    private static final String CONTENT_TYPES_NAMESPACE =
            "http://schemas.openxmlformats.org/package/2006/content-types";
    private static final String SPREADSHEET_NAMESPACE =
            "http://schemas.openxmlformats.org/spreadsheetml/2006/main";

    /**
     * Checks that the file is a readable OOXML package with the required workbook parts.
     * Only small metadata entries are inspected, so large worksheet data is never loaded.
     */
    public boolean isValidXlsx(Path file) {

        try (ZipFile zipFile = new ZipFile(file.toFile())) {

            ZipEntry contentTypes = zipFile.getEntry(CONTENT_TYPES_ENTRY);
            ZipEntry workbook = zipFile.getEntry(WORKBOOK_ENTRY);

            if (contentTypes == null || workbook == null) {
                return false;
            }

            return hasExpectedRoot(
                    zipFile,
                    contentTypes,
                    "Types",
                    CONTENT_TYPES_NAMESPACE
            ) && hasExpectedRoot(
                    zipFile,
                    workbook,
                    "workbook",
                    SPREADSHEET_NAMESPACE
            );

        } catch (IOException | RuntimeException exception) {
            return false;
        }
    }

    /**
     * Reads a bounded prefix of one package entry and verifies its root element.
     */
    private boolean hasExpectedRoot(
            ZipFile zipFile,
            ZipEntry entry,
            String expectedLocalName,
            String expectedNamespace) {

        XMLStreamReader reader = null;

        try (InputStream stream = zipFile.getInputStream(entry)) {

            byte[] prefix = new byte[MAX_METADATA_BYTES];
            int bytesRead = stream.readNBytes(prefix, 0, prefix.length);

            XMLInputFactory factory = XMLInputFactory.newFactory();
            factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
            factory.setProperty(
                    XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES,
                    false
            );

            reader = factory.createXMLStreamReader(
                    new ByteArrayInputStream(prefix, 0, bytesRead)
            );

            while (reader.hasNext()) {
                if (reader.next() == XMLStreamConstants.START_ELEMENT) {
                    return expectedLocalName.equals(reader.getLocalName())
                            && expectedNamespace.equals(reader.getNamespaceURI());
                }
            }

        } catch (IOException | XMLStreamException | RuntimeException exception) {
            return false;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (XMLStreamException ignored) {
                    // The entry has already been validated or rejected.
                }
            }
        }

        return false;
    }
}
