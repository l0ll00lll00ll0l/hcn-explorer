package com.hcn.controller;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import com.hcn.db.ActivityReadService;
import com.hcn.db.DatabaseService;
import com.hcn.db.DbBody;
import com.hcn.db.DbCacheService;
import com.hcn.db.DbInsertService;
import com.hcn.db.DbInterval;
import com.hcn.db.MatrixDeserializer;
import com.hcn.db.MatrixSerializer;
import com.hcn.event.ActivityCenter;
import com.hcn.newCore.*;
import com.hcn.newCore.interval.ActiveInterval;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
@Slf4j
public class NewCoreController {

    private Matrix matrix;
    private String activeTab = "matrix";
    private String activeSubTab = null;
    private String activeActivitiesSubTab = null;
    private int activeBodyList = -1;
    private int activeMatrixNodeIdx = 0;
    private final Map<Integer, Integer> activeBodyNodePerMatrixNode = new HashMap<>();
    private String currentLogLevel = "INFO";

    @Autowired
    private DbCacheService dbCacheService;

    @Autowired
    private DatabaseService databaseService;

    @Autowired
    private ActivityReadService activityReadService;

    @Autowired
    private DbInsertService dbInsertService;

    @GetMapping("/newcore")
    public String index(Model model, @RequestParam(defaultValue = "false") boolean dbMode) {
        if (matrix == null) {
            matrix = Matrix.builder().dbMode(dbMode).build();
            if (dbMode) {
                matrix.setDbInsertService(dbInsertService);
                matrix.setDbName(databaseService.assignDbName());
                if (!databaseService.databaseExists(matrix.getDbName())) {
                    databaseService.createDatabase(matrix.getDbName());
                }
                databaseService.createPermanentTables(matrix.getDbName());
                dbInsertService.setTargetDb(matrix.getDbName());
                dbCacheService.setDbName(matrix.getDbName());
                dbCacheService.setMatrix(matrix);
            }
            matrix.initialize();
        }
        model.addAttribute("matrix", matrix);
        model.addAttribute("logLevel", currentLogLevel);
        model.addAttribute("activeTab", activeTab);
        model.addAttribute("activeSubTab", activeSubTab);
        return "newcore";
    }

    @GetMapping("/bodybuffer")
    public String bodyBuffer(Model model) {
        if (matrix == null) {
            matrix = Matrix.builder().build();
            matrix.initializeBodyBuffer();
        }
        model.addAttribute("matrix", matrix);
        model.addAttribute("logLevel", currentLogLevel);
        model.addAttribute("activeTab", activeTab);
        model.addAttribute("activeSubTab", activeSubTab);
        return "bodybuffer";
    }

    @GetMapping("/bodybuffer/tab")
    public String bodyBufferTab(Model model,
                                @RequestParam String tab,
                                @RequestParam(defaultValue = "") String subtab,
                                @RequestParam(defaultValue = "0") int matrixNodeIdx,
                                @RequestParam(defaultValue = "-1") int bodyNodeId) {
        return tab(model, tab, subtab, matrixNodeIdx, bodyNodeId, -1, true);
    }

    @PostMapping("/bodybuffer/prove")
    @ResponseBody
    public String bodyBufferProve(@RequestParam(defaultValue = "1") int count) {
        if (matrix != null && !ActivityCenter.isProving()) {
            new Thread(() -> matrix.proveNextBodyBuffer(count)).start();
        }
        return "ok";
    }

    @GetMapping("/bodybuffer/progress")
    @ResponseBody
    public String bodyBufferProgress() {
        return progress();
    }

    @PostMapping("/bodybuffer/loglevel")
    public String bodyBufferLogLevel(@RequestParam String level) {
        currentLogLevel = level.toUpperCase();
        LoggerContext ctx = (LoggerContext) LoggerFactory.getILoggerFactory();
        ctx.getLogger("com.hcn.newCore").setLevel(Level.toLevel(currentLogLevel));
        ctx.getLogger("com.hcn.controller").setLevel(Level.toLevel(currentLogLevel));
        return "redirect:/bodybuffer";
    }

    @GetMapping("/newcore/bodynode-matrixnode")
    public String bodynodeMatrixNode(Model model,
                                     @RequestParam(defaultValue = "0") int matrixNodeIdx) {
        activeMatrixNodeIdx = matrixNodeIdx;
        List<MatrixNode> chain = getMatrixChain();
        MatrixNode node = chain.get(activeMatrixNodeIdx);
        List<BodyNode> bodyNodes = getBodyNodes(node);
        int activeBodyNodeId = activeBodyNodePerMatrixNode.computeIfAbsent(matrixNodeIdx,
            k -> bodyNodes.isEmpty() ? -1 : node.getLargestActiveBodyNode().getBodyNodeId());
        model.addAttribute("matrixNodeIdx", matrixNodeIdx);
        model.addAttribute("bodyNodes", bodyNodes);
        model.addAttribute("activeBodyNodeId", activeBodyNodeId);
        return "tabs/bodynode-matrixnode :: content";
    }

    @GetMapping("/newcore/bodynode-detail")
    public String bodynodeDetail(Model model,
                                 @RequestParam(defaultValue = "0") int matrixNodeIdx,
                                 @RequestParam(defaultValue = "-1") int bodyNodeId) {
        activeMatrixNodeIdx = matrixNodeIdx;
        if (bodyNodeId >= 0) activeBodyNodePerMatrixNode.put(matrixNodeIdx, bodyNodeId);
        int activeBodyNodeId = activeBodyNodePerMatrixNode.getOrDefault(matrixNodeIdx, -1);
        List<MatrixNode> chain = getMatrixChain();
        MatrixNode node = chain.get(activeMatrixNodeIdx);
        BodyNode selected = node.getBodyNode(activeBodyNodeId);
        if (selected == null) selected = node.getLargestActiveBodyNode();
        model.addAttribute("selectedBodyNode", selected);
        model.addAttribute("matrixNode", node);
        return "tabs/bodynode-detail :: content";
    }

    @GetMapping("/newcore/tab")
    public String tab(Model model,
                      @RequestParam String tab,
                      @RequestParam(defaultValue = "") String subtab,
                      @RequestParam(defaultValue = "-1") int matrixNodeIdx,
                      @RequestParam(defaultValue = "-1") int bodyNodeId,
                      @RequestParam(defaultValue = "-1") int lapi,
                      @RequestParam(defaultValue = "true") boolean activeOnly) {
        activeTab = tab;
        model.addAttribute("matrix", matrix);
        List<MatrixNode> chain = getMatrixChain();
        model.addAttribute("matrixChain", chain);

        switch (tab) {
            case "bodybuffer" -> {
                model.addAttribute("matrixChain", getMatrixChain());
            }
            case "matrix" -> {
                List<List<BodyNodeRow>> bodyNodesPerNode = new ArrayList<>();

                for (MatrixNode node : chain) {
                    List<BodyNodeRow> rows = new ArrayList<>();
                    //BodyNode walker = node.getSmallestActiveBodyNode();

                    //System.out.println("MN: " +node.getFirstPrime().getIndex());
                    List<BodyNode> activeNodes = node.GUIgetActiveBodyNodes();
                    for (BodyNode bn : activeNodes) {
                        List<PncRow> pncs = new ArrayList<>();
                        List<ParentNodeConnection> activePncs = bn.GUIgetActivePncs();
                        for (ParentNodeConnection pnc : activePncs) {
                            pncs.add(0, new PncRow(pnc.getParentBodyProvider().getBodyNodeId(), pnc.getLimitBody() != null ? guiString(pnc.getLimitBody()) : "null", pnc.isHasActiveOffspring() ? "true" : "false", pnc.isExtendable() ? "#90ee90" : "#d0d0d0"));
                            //System.out.println("TYTUTYU1: " + pnc.toString());
                        }
                        ParentNodeConnection nextActive = bn.getNextActiveParentNodeConnection();
                        if (nextActive != null) {
                            pncs.add(0, new PncRow(nextActive.getParentBodyProvider().getBodyNodeId(), nextActive.getJoiningParentBody() != null ? nextActive.calculateJoiningValue().toString() : "null", "", "white"));
                            //System.out.println("TYTUTYU2: " + nextActive.toString());
                        }
                        rows.add(0, new BodyNodeRow(bn.getBodyNodeId(), bn.getValue().toString(), bn.getFactor().toString(), pncs, bn.getActiveOffspringCounter(), bn.isExtendable() ? "#90ee90" : "#d0d0d0"));
                        //System.out.println("BN1: " + bn.getBodyNodeId());
                    }
                    BodyNode nextBodyNode = node.getNextBodyNode();
                    List<PncRow> pncs = new ArrayList<>();
                    ParentNodeConnection nextActive = nextBodyNode.getNextActiveParentNodeConnection();
                    if (nextActive != null) {
                        pncs.add(0, new PncRow(nextActive.getParentBodyProvider().getBodyNodeId(), nextBodyNode.getJoiningParentBody() != null ? nextBodyNode.calculateJoiningValue().toString() : "null", "", "white"));
                        //System.out.println("TYTUTYU3: " + nextActive.toString());
                    }
                    rows.add(0, new BodyNodeRow(nextBodyNode.getBodyNodeId(), nextBodyNode.getValue().toString(), nextBodyNode.getFactor().toString(), pncs, nextBodyNode.getActiveOffspringCounter(), "white"));
                    //System.out.println("BN2: " + nextBodyNode.getBodyNodeId());

                    bodyNodesPerNode.add(rows);

                    /*
                    BodyNode walker = node.getSmallestActiveBodyNode();
                    boolean firstExtendableFound = false;
                    while (walker != null) {
                        if (!firstExtendableFound && walker.isExtendable()) firstExtendableFound = true;
                        String bg = !firstExtendableFound ? "#d0d0d0" : walker == node.getNextBodyNode() ? "white" : "#90ee90";
                        List<PncRow> pncs = new ArrayList<>();
                        ParentNodeConnection pnc = walker.getSmallestActiveParentNodeConnection();
                        if (pnc != null) {
                            while (pnc.getPrevPnc() != null) pnc = pnc.getPrevPnc();
                            while (pnc != null && !pnc.isHasActiveOffspring() && !firstExtendableFound) pnc = pnc.getNextPnc();
                        }

                        while (pnc != null) {
                            pncs.add(0, new PncRow(pnc.getParentBodyProvider().getBodyNodeId(), pnc.getLimitBody() != null ? guiString(pnc.getLimitBody()) : "null", pnc.isHasActiveOffspring() ? "true" : "false", pnc.isExtendable() ? "#90ee90" : "#d0d0d0"));
                            pnc = pnc.getNextPnc();
                        }
                        ParentNodeConnection nextActive = walker.getNextActiveParentNodeConnection();
                        if (nextActive != null) {
                            pncs.add(0, new PncRow(nextActive.getParentBodyProvider().getBodyNodeId(), nextActive.getJoiningParentBody() != null ? nextActive.calculateJoiningValue().toString() : "null", "", "white"));
                        }
                        rows.add(0, new BodyNodeRow(walker.getBodyNodeId(), walker.getValue().toString(), walker.getFactor().toString(), pncs, walker.getActiveOffspringCounter(), bg));
                        walker = walker.getLargerBodyNode();
                    }

                     */
                }
                model.addAttribute("bodyNodesPerNode", bodyNodesPerNode);
                model.addAttribute("bodyBuffer", com.hcn.newCore.Body.getBodyBuffer());
            }
            case "bodylist" -> {
                activeBodyList = matrixNodeIdx == -1 ? (activeBodyList == -1 ? chain.size() - 1 : activeBodyList) : matrixNodeIdx;
                model.addAttribute("activeBodyList", activeBodyList);
                model.addAttribute("activeOnly", activeOnly);
            }
            case "bodynode" -> {
                if (matrixNodeIdx >= 0) activeMatrixNodeIdx = matrixNodeIdx;
                if (bodyNodeId >= 0) activeBodyNodePerMatrixNode.put(activeMatrixNodeIdx, bodyNodeId);
                model.addAttribute("activeMatrixNodeIdx", activeMatrixNodeIdx);
            }
            case "database" -> {
                activeSubTab = subtab.isEmpty() ? (activeSubTab != null ? activeSubTab : "hcn") : subtab;
                model.addAttribute("activeSubTab", activeSubTab);
                if (!subtab.isEmpty()) {
                    if (activeSubTab.equals("hcn")) {
                        Integer highestLapi = dbCacheService.getHighestLapi();
                        int rightLapi = (lapi > 0) ? lapi : (highestLapi != null ? highestLapi : -1);
                        if (rightLapi > 0) {
                            int leftLapi = rightLapi - 1;
                            dbCacheService.generateHcnData(leftLapi, rightLapi);
                            model.addAttribute("leftInterval", dbCacheService.getIntervalCache().get(leftLapi));
                            model.addAttribute("rightInterval", dbCacheService.getIntervalCache().get(rightLapi));
                            model.addAttribute("highestLapi", highestLapi);
                            model.addAttribute("intervalCacheSize", dbCacheService.getIntervalCacheSize());
                            model.addAttribute("bodyCacheSize", dbCacheService.getBodyCacheSize());
                        }
                    }
                    if (activeSubTab.equals("body")) {
                        int width = lapi > 0 ? lapi : 0;
                        if (width > 0) dbCacheService.initialBodySubTabData(width);
                        model.addAttribute("bodyWidth", width);
                        model.addAttribute("activeBodyCount", dbCacheService.getActiveBodyCount());
                    }
                    if (activeSubTab.equals("interval")) {
                        int width = lapi > 0 ? lapi : 0;
                        if (width > 0) dbCacheService.initialIntervalSubTabData(width);
                        model.addAttribute("intervalWidth", width);
                        model.addAttribute("activeIntervalCount", dbCacheService.getActiveIntervalCount());
                        return "tabs/database-interval";
                    }
                    return "tabs/database-" + activeSubTab;
                }
            }
            case "activities" -> {
                activeActivitiesSubTab = subtab.isEmpty() ? (activeActivitiesSubTab != null ? activeActivitiesSubTab : "sqlactivity") : subtab;
                model.addAttribute("activeActivitiesSubTab", activeActivitiesSubTab);
                if (!subtab.isEmpty()) {
                    if (activeActivitiesSubTab.equals("sqlactivity") || activeActivitiesSubTab.equals("matrixactivity")) {
                        String db = matrix.getDbName();
                        model.addAttribute("dbMatrixMainActivities", activityReadService.getMatrixMainActivities(db));
                        if (activeActivitiesSubTab.equals("matrixactivity")) {
                            model.addAttribute("dbMatrixExtensionActivities", activityReadService.getMatrixExtensionActivities(db));
                            model.addAttribute("dbHcnGenerationActivities",   activityReadService.getHcnGenerationActivities(db));
                            model.addAttribute("dbApiNodeCreationActivities", activityReadService.getApiNodeCreationActivities(db));
                            model.addAttribute("dbTransitionNodeActivities",  activityReadService.getTransitionNodeCreationActivities(db));
                        }
                        if (activeActivitiesSubTab.equals("sqlactivity")) {
                            model.addAttribute("dbSqlInsertActivities", activityReadService.getSqlInsertActivities(db));
                        }
                    }
                    return "tabs/activities-" + activeActivitiesSubTab + " :: content";
                }
            }
            case "sqlactivity" -> {}
        }
        return "tabs/" + tab + " :: content";
    }

    private String getBodyNodesPerMatrixNodeJson(List<MatrixNode> chain) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < chain.size(); i++) {
            if (i > 0) sb.append(",");
            MatrixNode node = chain.get(i);
            sb.append("[");
            boolean first = true;
            BodyNode bn = node.getLargestActiveBodyNode();
            while (bn != null) {
                if (!first) sb.append(","); first = false;
                sb.append("{\"id\":").append(bn.getBodyNodeId()).append(",\"value\":\"").append(bn.getValue()).append("\",\"factor\":\"").append(bn.getFactor()).append("\"}");
                bn = bn.getSmallerBodyNode();
            }
            sb.append("]");
        }
        return sb.append("]").toString();
    }

    @PostMapping("/newcore/loglevel")
    public String setLogLevel(@RequestParam String level) {
        currentLogLevel = level.toUpperCase();
        LoggerContext ctx = (LoggerContext) LoggerFactory.getILoggerFactory();
        ctx.getLogger("com.hcn.newCore").setLevel(Level.toLevel(currentLogLevel));
        ctx.getLogger("com.hcn.controller").setLevel(Level.toLevel(currentLogLevel));
        return "redirect:/newcore";
    }

    @PostMapping("/newcore/save")
    public String save() {
        if (matrix != null && !ActivityCenter.isProving()) {
            if (matrix.getDbName() == null) {
                matrix.setDbName(databaseService.assignDbName());
            }
            if (!databaseService.databaseExists(matrix.getDbName())) {
                databaseService.createDatabase(matrix.getDbName());
            } else {
                databaseService.truncateTmpTables(matrix.getDbName());
            }
            MatrixSerializer serializer = new MatrixSerializer();
            serializer.assignTempIds(matrix);
            JdbcTemplate dbTemplate = databaseService.createTemplateForDb(matrix.getDbName());
            //dbTemplate.execute(serializer.buildMatrixNodeInsert());
            dbTemplate.execute(serializer.buildPrimeInsert(matrix));
            dbTemplate.execute(serializer.buildLapiInsert(matrix));
            String lapiHcnInsert = serializer.buildLapiHcnInsert(matrix);
            if (lapiHcnInsert != null) dbTemplate.execute(lapiHcnInsert);
            String refIntervalHcnInsert = serializer.buildReferenceIntervalHcnInsert(matrix);
            if (refIntervalHcnInsert != null) dbTemplate.execute(refIntervalHcnInsert);
            dbTemplate.execute(serializer.buildBodyInsert());
            dbTemplate.execute(serializer.buildBodyNodeInsert());
            dbTemplate.execute(serializer.buildHcnInsert());
            dbTemplate.execute(serializer.buildMatrixInsert(matrix));
        }
        return "redirect:/newcore";
    }

    @GetMapping("/newcore/load")
    public String load(@RequestParam String db) {
        JdbcTemplate dbTemplate = databaseService.createTemplateForDb(db);
        MatrixDeserializer deserializer = new MatrixDeserializer(dbTemplate, dbInsertService);
        matrix = deserializer.load();
        matrix.setDbName(db);
        if (matrix.isDbMode()) {
            dbInsertService.setTargetDb(db);
            dbCacheService.setDbName(db);
            dbCacheService.setMatrix(matrix);
        }
        activeTab = "matrix";
        activeSubTab = null;
        activeActivitiesSubTab = null;
        activeBodyList = -1;
        return "redirect:/newcore";
    }

    @GetMapping("/newcore/quit")
    public String quit() {
        Prime.reset();
        Passing.reset();
        RecorderBody.reset();
        TransitionNode.reset();
        HcnGenerator.reset();
        com.hcn.newCore.interval.ActiveInterval.reset();
        com.hcn.newCore.interval.ReferenceInterval.reset();
        Matrix.reset();
        ActivityCenter.reset();
        Body.reset();
        matrix = null;
        activeTab = "matrix";
        activeSubTab = null;
        activeActivitiesSubTab = null;
        activeBodyList = -1;
        return "redirect:/";
    }

    @PostMapping("/newcore/prove")
    @ResponseBody
    public String prove(@RequestParam(defaultValue = "1") int count) {
        if (!ActivityCenter.isProving()) {
            ActivityCenter.setProving(true);
            dbCacheService.clear();
            new Thread(() -> matrix.proveNextLapi(count)).start();
        }
        return "{\"started\":true}";
    }

    @GetMapping("/newcore/db/bodies/more")
    @ResponseBody
    public String fetchMoreBodies(@RequestParam int firstIdx, @RequestParam int step) {
        dbCacheService.fetchOrderBodies(firstIdx, step);
        return getGraphBodiesJson();
    }

    @GetMapping("/newcore/db/bodies")
    @ResponseBody
    public String getGraphBodies() { return getGraphBodiesJson(); }

    @GetMapping("/newcore/db/intervals")
    @ResponseBody
    public String getGraphIntervals() { return getGraphIntervalsJson(); }

    @GetMapping("/newcore/db/intervals/more")
    @ResponseBody
    public String fetchMoreIntervals(@RequestParam int firstLapi, @RequestParam int step) {
        dbCacheService.fetchOrderIntervals(firstLapi, step);
        return getGraphIntervalsJson();
    }

    @GetMapping("/newcore/db/intervals/meta")
    @ResponseBody
    public String getIntervalMeta() {
        return "{\"maxSize\":" + dbCacheService.getMaxIntervalSize()
             + ",\"maxActiveBodyCount\":" + dbCacheService.getMaxIntervalActiveBodyCount() + "}";
    }

    private String getGraphBodiesJson() {
        List<DbBody> bodies = dbCacheService.getGraphBodies();
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (DbBody b : bodies) {
            if (!first) sb.append(",");
            first = false;
            //TODO: restore after DbBody is updated
            //sb.append("{\"firstHcn\":").append(b.getFirstHcnLapi() != null ? b.getFirstHcnLapi() : "null")
            //  .append(",\"firstSuperior\":").append(b.getFirstSuperiorHcnLapi() != null ? b.getFirstSuperiorHcnLapi() : "null")
            //  .append(",\"firstDominated\":").append(b.getFirstDominatedHcnLapi() != null ? b.getFirstDominatedHcnLapi() : "null")
            //  .append(",\"label\":\"").append(b.toString().replace("\"", "\\\"")).append("\"}");
            sb.append("{\"label\":\"").append(b.toString().replace("\"", "\\\"")).append("\"}");
        }
        return sb.append("]").toString();
    }

    private String getGraphIntervalsJson() {
        List<DbInterval> intervals = dbCacheService.getGraphIntervals();
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (DbInterval iv : intervals) {
            if (!first) sb.append(",");
            first = false;
            sb.append("{\"lapi\":").append(iv.getLapi())
              .append(",\"size\":").append(iv.getSize())
              .append(",\"activeBodyCount\":").append(iv.getActiveBodyCount())
              .append(",\"selfReferred\":").append(iv.getReferenceInterval() != null && iv.getReferenceInterval() == iv.getLapi())
              .append(",\"extensions\":[");
            for (int i = 0; i < iv.getExtensions().size(); i++) {
                var ext = iv.getExtensions().get(i);
                if (i > 0) sb.append(",");
                sb.append("{\"index\":").append(ext.getIndex())
                  .append(",\"power\":").append(ext.getPower())
                  .append(",\"createdActive\":").append(ext.getCreatedActiveBodyCount())
                  .append(",\"deletedActive\":").append(ext.getDeletedActiveBodyCount())
                  .append(",\"deletedDeactivated\":").append(ext.getDeletedDeactivatedBodyCount())
                  .append("}");
            }
            sb.append("]}");
        }
        return sb.append("]").toString();
    }

    @GetMapping("/newcore/hcnprojection/intervals")
    @ResponseBody
    public List<String> hcnProjectionIntervals() {
        return com.hcn.newCore.interval.ReferenceInterval.getCurrentReferenceInterval().getActiveIntervals()
                .stream().map(Object::toString).toList();
    }

    public record HcnProjectionRow(int index, Integer order, Integer skipCount, int lapi, String body, String value, String factor, boolean firstRecorder) {}

    @GetMapping("/newcore/hcnprojection/hcns")
    @ResponseBody
    public List<HcnProjectionRow> hcnProjectionHcns(@RequestParam int index) {
        ActiveInterval activeInterval = com.hcn.newCore.interval.ReferenceInterval.getCurrentReferenceInterval().getActiveIntervals().get(index);
        Set<Integer> newRecorderdHcnOrders = new HashSet<>();
        Map<Integer, Integer> skipsAtHcnOrder = new HashMap<>();
        activeInterval.getActivityZones().forEach(activityZone -> {
            activityZone.getHcns().forEach(hcn -> newRecorderdHcnOrders.add(hcn.getOrder()));
            if (activityZone.getSkippingCount() > 0) {
                skipsAtHcnOrder.put(activityZone.getHcnOrder(), activityZone.getSkippingCount());
            }
        });
        List<com.hcn.newCore.Hcn> hcns = com.hcn.newCore.interval.ReferenceInterval.getHcnProjections(index);
        List<HcnProjectionRow> rows = new ArrayList<>();
        for (int i = 0; i < hcns.size(); i++) {
            com.hcn.newCore.Hcn hcn = hcns.get(i);
            int skipCount = skipsAtHcnOrder.containsKey(hcn.getOrder()) ? skipsAtHcnOrder.get(hcn.getOrder()) : 0;
            rows.add(new HcnProjectionRow(i + 1, hcn.getOrder(), skipCount < 1 ? null : skipCount, hcn.getLapiIndex(), hcn.getHcnGenerator().toString(),
                    hcn.getValue().toString(), hcn.getFactor().toString(), newRecorderdHcnOrders.contains(hcn.getOrder())));
        }
        return rows;
    }


    @GetMapping("/newcore/progress")
    @ResponseBody
    public String progress() {
        if (matrix == null) return "{\"proving\":false,\"progress\":0,\"target\":0}";
        return "{\"proving\":" + ActivityCenter.isProving() + ",\"progress\":" + ActivityCenter.getProveProgress() + ",\"target\":" + ActivityCenter.getProveTarget() + "}";
    }

    public List<MatrixNode> getMatrixChain() {
        List<MatrixNode> chain = new ArrayList<>();
        MatrixNode current = TransitionNode.lastTransition;
        while (current != null) {
            chain.add(current);
            current = current.getPrevMatrixNode();
        }
        Collections.reverse(chain);
        return chain;
    }



    public List<Body> getBodies(MatrixNode node, boolean activeOnly) {
        List<Body> bodies = new ArrayList<>();
        Body current = node.getSmallestActiveBody();
        if (!activeOnly) {
            while (current.getSmallerBody() != null) current = current.getSmallerBody();
        }
        while (current != null) { bodies.add(current); current = current.getLargerBody(); }
        return bodies;
    }

    public int getPassingCounter() {
        return Matrix.getPassingCounter();
    }

    public List<HcnGenerator> getHcnGenerators() {
        if (RecorderBody.getFirstRecorder() == null) {return new ArrayList<>();}
        HcnGenerator current = RecorderBody.getFirstRecorder().getHcnGenerator();
        List<HcnGenerator> bodies = new ArrayList<>();
        while (current != null) {
            bodies.add(current);
            current = current.getNextHcnGenerator();
        }
        return bodies;
    }

    public List<HcnGenerator> getDeactivatedHcnGenerators() {
        HcnGenerator current = HcnGenerator.getLastHcnGenerator();
        if (current == null) {return new ArrayList<>();}

        while (current.getPreviousHcnGenerator() != null) {current = current.getPreviousHcnGenerator();}
        List<HcnGenerator> bodies = new ArrayList<>();

        if (RecorderBody.getFirstRecorder() != null)  {
            while (!current.equals(RecorderBody.getFirstRecorder().getHcnGenerator())) {
                bodies.add(current);
                current = current.getNextHcnGenerator();
            }
        } else {
            while (current != null) {
                bodies.add(current);
                current = current.getNextHcnGenerator();
            }
        }

        return bodies;
    }


    public String guiString(Body body) {
        if (body == null) return "";
        if (body.getBodyNode() == null) return "DELETED BODY";
        StringBuilder sb = new StringBuilder();
        buildGuiString(body, sb);
        return sb.toString();
    }

    private void buildGuiString(Body body, StringBuilder sb) {
        if (body.getParent() != null) {
            buildGuiString(body.getParent(), sb);
            sb.append(", ");
        }
        BodyNode node = body.getBodyNode();
        if (node.getParentNode() instanceof ApiNode apiNode) {
            String idx = apiNode.getFirstPrime() != null ? String.valueOf(apiNode.getFirstPrime().getIndex()) : "?";
            sb.append("p").append(idx).append("^").append(node.getBodyNodeId());
        } else {
            sb.append("t").append(node.getBodyNodeId());
        }
    }


    public ActiveInterval getCurrentInterval() {
        return ActiveInterval.getCurrentActiveInterval();
    }

    public List<Passing> getPassingZoneList() {
        List<Passing> list = new ArrayList<>();
        Passing walker = Passing.getLowestPassing();
        while (walker != null) {
            list.add(walker);
            walker = walker.getNextPassing();
        }
        return list;
    }

    public List<Hcn> getGeneratedRecorderHcns(HcnGenerator hcnGenerator) {
        if (hcnGenerator.getRecorderBody() != null) return hcnGenerator.getRecorderBody().getGeneratedRecorderHcns();
        return List.of();
    }

    public ScientificNumber getCurrentIntervalTargetValue() {
        return Matrix.getTargetValue();
    }

    public record ActiveIntervalHcnRow(String bodyChain, String lapi, String value, String factor, boolean firstOfInterval, boolean lastOfZone) {}
    public record ActiveIntervalZoneRow(Integer orderGroup, Integer skippingCount, List<ActiveIntervalHcnRow> hcns, int zoneRows) {}
    public record ActiveIntervalRow(Integer interval, String offset, Integer postRecorderListSize, List<ActiveIntervalZoneRow> zones, int totalRows) {}

    public List<ActiveIntervalRow> getProcessedPassings() {
        List<ActiveIntervalRow> rows = new ArrayList<>();
        boolean firstAi = true;
        for (com.hcn.newCore.interval.ActiveInterval ai : com.hcn.newCore.interval.ReferenceInterval.getCurrentReferenceInterval().getActiveIntervals()) {
            List<ActiveIntervalZoneRow> zones = new ArrayList<>();
            boolean firstZone = true;
            for (var zone : ai.getActivityZones()) {
                boolean isFirstRow = !firstAi && firstZone;
                List<ActiveIntervalHcnRow> hcns;
                if (zone.getHcns().isEmpty()) {
                    hcns = List.of(new ActiveIntervalHcnRow(null, null, null, null, isFirstRow, true));
                } else {
                    boolean[] first = {true};
                    List<Hcn> zoneHcns = zone.getHcns();
                    hcns = zoneHcns.stream().map(h -> {
                        boolean mark = isFirstRow && first[0];
                        first[0] = false;
                        boolean last = zoneHcns.indexOf(h) == zoneHcns.size() - 1;
                        return new ActiveIntervalHcnRow(h.getHcnGenerator().toString(), "[" + h.getLapiIndex() + "]", h.getValue().toString(), h.getFactor().toString(), mark, last);
                    }).toList();
                }
                int zoneRows = hcns.size();
                zones.add(new ActiveIntervalZoneRow(zone.getHcnOrder(), zone.getSkippingCount(), hcns, zoneRows));
                firstZone = false;
            }
            int totalRows = zones.stream().mapToInt(ActiveIntervalZoneRow::zoneRows).sum();
            rows.add(new ActiveIntervalRow(ai.getInterval(), ai.getFirstRecorder().getHcnGenerator().toString(), ai.getPostRecorderListSize(), zones, totalRows));
            firstAi = false;
        }
        return rows;
    }

    public List<RecorderBody> getRecorderList() {
        List<RecorderBody> result = new ArrayList<>();
        result.add(RecorderBody.getFirstRecorder());
        RecorderBody current = RecorderBody.getFirstRecorder().getNextRecorder();

        while (!current.equals(RecorderBody.getFirstRecorder())) {
            result.add(current);
            current = current.getNextRecorder();
        }
        return result;
    }

    public record OffspringCell(String label, String bg, String color) {}
    public record PncRow(int parentBodyNodeId, String limitBody, String activeBodyCounter, String bg) {}
    public record BodyNodeRow(int bodyNodeId, String value, String factor, List<PncRow> pncs, int activeOffspringCounter, String bg) {}

    public List<OffspringCell> activeOffspringCells(Body body) {
        List<OffspringCell> cells = new ArrayList<>();
        body.getActtiveOffsprings().forEach(b -> cells.add(new OffspringCell(bodyNodeLabel(b), null, null)));
        return cells;
    }

    public List<OffspringCell> offspringCells(Body body) {
        List<OffspringCell> cells = new ArrayList<>();
        body.getOffsprings().forEach(b -> cells.add(new OffspringCell(bodyNodeLabel(b), null, null)));
        return cells;
    }

    private String bodyNodeLabel(Body b) {
        BodyNode node = b.getBodyNode();
        return node.getParentNode() instanceof ApiNode ? String.valueOf(node.getBodyNodeId()) : "t" + node.getBodyNodeId();
    }

    public String matrixNodeLabel(MatrixNode node) {
        if (node instanceof ApiNode a) {
            return a.getFirstPrime() != null ? "p" + a.getFirstPrime().getIndex() : "p?";
        }
        if (node instanceof TransitionNode t) {
            String from = t.getFirstPrime() != null ? "p" + t.getFirstPrime().getIndex() : "p?";
            String to = t.getLastPrime() != null ? "p" + t.getLastPrime().getIndex() : "p?";
            return from + "→" + to;
        }
        return "";
    }

    public List<BodyNode> getBodyNodes(MatrixNode node) {
        List<BodyNode> result = new ArrayList<>();
        BodyNode walker = node.getSmallestActiveBodyNode();
        while (walker != null) { result.add(0, walker); walker = walker.getLargerBodyNode(); }
        return result;
    }

    public int totalActiveBodyCount(MatrixNode node) {
        return 0;
    }

    public int totalDeactivatedBodyCount(MatrixNode node) {
        return 0;
    }


    public int totalActiveHcnGen(BodyNode bn) {
        return 0;
    }


}
