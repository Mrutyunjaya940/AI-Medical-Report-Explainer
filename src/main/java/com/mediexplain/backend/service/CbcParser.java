package com.mediexplain.backend.service;

import com.mediexplain.backend.entity.Observation;
import com.mediexplain.backend.enums.ComparisonStatus;
import com.mediexplain.backend.enums.ValueQualifier;
import com.mediexplain.backend.repository.TestCatalogEntryRepository;
import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CbcParser {
    private final TestCatalogEntryRepository catalog;
    private static final Map<String,String> CODES = Map.ofEntries(
            Map.entry("hb","HGB"), Map.entry("hgb","HGB"), Map.entry("hemoglobin","HGB"),
            Map.entry("haemoglobin","HGB"), Map.entry("wbc","WBC"), Map.entry("tlc","WBC"),
            Map.entry("rbc","RBC"), Map.entry("platelets","PLT"), Map.entry("platelet count","PLT"),
            Map.entry("plt","PLT"), Map.entry("hct","HCT"), Map.entry("pcv","HCT"),
            Map.entry("mcv","MCV"), Map.entry("mch","MCH"), Map.entry("mchc","MCHC"),
            Map.entry("rdw","RDW"), Map.entry("neutrophils","NEUT"), Map.entry("lymphocytes","LYMPH"));
    private static final String NUMBER = "[0-9]{1,10}(?:\\.[0-9]{1,8})?";
    private static final String RANGE = "(" + NUMBER + ")\\s*[-–]\\s*(" + NUMBER + ")";
    private static final Pattern ROW = Pattern.compile("^([A-Za-z ]{2,36}?)\\s*:?\\s+([<>]?" + NUMBER + ")\\s+(\\S{1,24})(?:\\s+(" + RANGE + "))?$");
    private static final Pattern INTERVAL = Pattern.compile(RANGE);

    public List<Observation> parse(String text) {
        List<Observation> results = new ArrayList<>();
        for (String line : text.lines().toList()) {
            if (line.length() > 180) continue;
            var m = ROW.matcher(line.strip());
            if (!m.matches() || code(m.group(1)) == null) continue;
            var o = new Observation();
            o.setOriginalTestName(m.group(1));
            o.setRawValue(m.group(2));
            o.setRawUnit(m.group(3));
            o.setRawReferenceRange(m.group(4));
            o.setSourceExcerpt(line);
            calculate(o);
            results.add(o);
        }
        return results;
    }

    private String code(String name) { return CODES.get(name.strip().toLowerCase(Locale.ROOT)); }

    public void calculate(Observation o) {
        o.setTestId(null);
        var code = code(o.getOriginalTestName());
        if (code != null) catalog.findByCodeAndActiveTrue(code).ifPresent(t -> o.setTestId(t.getId()));
        o.setNumericValue(null);
        o.setValueQualifier(null);
        o.setRangeLow(null);
        o.setRangeHigh(null);
        o.setLowInclusive(null);
        o.setHighInclusive(null);
        o.setComparisonStatus(ComparisonStatus.UNDETERMINED);
        if (!o.getRawValue().matches(NUMBER)) return;
        var value = new BigDecimal(o.getRawValue());
        o.setNumericValue(value);
        o.setValueQualifier(ValueQualifier.EQ);
        var range = INTERVAL.matcher(Objects.toString(o.getRawReferenceRange(),"").strip());
        if (!range.matches() || o.getRawUnit() == null || o.getRawUnit().isBlank()) return;
        var low = new BigDecimal(range.group(1));
        var high = new BigDecimal(range.group(2));
        if (low.compareTo(high) >= 0) return;
        o.setRangeLow(low);
        o.setRangeHigh(high);
        o.setLowInclusive(true);
        o.setHighInclusive(true);
        o.setComparisonStatus(value.compareTo(low)<0 ? ComparisonStatus.BELOW :
                value.compareTo(high)>0 ? ComparisonStatus.ABOVE : ComparisonStatus.WITHIN);
    }
}
