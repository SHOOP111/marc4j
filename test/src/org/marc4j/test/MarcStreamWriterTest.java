package org.marc4j.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;
import org.marc4j.MarcException;
import org.marc4j.MarcSplitStreamWriter;
import org.marc4j.MarcStreamReader;
import org.marc4j.MarcStreamWriter;
import org.marc4j.marc.DataField;
import org.marc4j.marc.MarcFactory;
import org.marc4j.marc.Record;
import org.marc4j.test.utils.StaticTestRecords;
import org.marc4j.test.utils.TestUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Collections;

/**
 * Created with IntelliJ IDEA.
 * User: ses
 * Date: 3/2/13
 * Time: 5:58 PM
 * To change this template use File | Settings | File Templates.
 */
public class MarcStreamWriterTest {
    @Test
    public void testMarcStreamWriter() throws Exception {

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        MarcStreamWriter writer = new MarcStreamWriter(out);
        for (Record record : StaticTestRecords.summerland) {
            writer.write(record);
        }
        writer.close();
        TestUtils.validateBytesAgainstFile(out.toByteArray(), StaticTestRecords.RESOURCES_SUMMERLAND_MRC);
    }

    private Record contentsRecord(String contents) {
        MarcFactory factory = MarcFactory.newInstance();
        Record record = factory.newRecord();
        record.addVariableField(factory.newDataField("505", '0', ' ', "a", contents));
        return record;
    }

    private void checkFieldLengthLimit(MarcStreamWriter writer, ByteArrayOutputStream out) {
        // 9994 UTF-8 bytes plus two indicators, subfield delimiter, code and field terminator.
        String contents = String.join("", Collections.nCopies(4997, "é"));
        try {
            writer.write(contentsRecord(contents + "x"));
            fail("Expected a 10000-byte field to be rejected");
        } catch (MarcException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("field that is too long"));
        }
        assertEquals(0, out.size());

        // A rejected field must not prevent the next record from being written.
        writer.write(contentsRecord(contents));
        writer.close();
        Record result = new MarcStreamReader(new ByteArrayInputStream(out.toByteArray())).next();
        assertEquals(contents, ((DataField) result.getVariableField("505")).getSubfield('a').getData());
    }

    @Test
    public void testFieldLengthLimit() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        checkFieldLengthLimit(new MarcStreamWriter(out, "UTF-8"), out);
    }

    @Test
    public void testSplitWriterFieldLengthLimit() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        checkFieldLengthLimit(new MarcSplitStreamWriter(out, "UTF-8", 70000, "505"), out);
    }

    @Test
    public void testAllowOversizeField() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        MarcStreamWriter writer = new MarcStreamWriter(out, "UTF-8", true);
        String contents = String.join("", Collections.nCopies(12000, "x"));
        writer.write(contentsRecord(contents));
        writer.close();
        assertTrue(out.toString("UTF-8").contains(contents));
    }
}
