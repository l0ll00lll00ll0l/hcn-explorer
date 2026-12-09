package com.hcn.newCore;

import com.hcn.db.DbInsertService;
import com.hcn.event.ActivityCenter;
import com.hcn.newCore.interval.ActiveInterval;
import com.hcn.newCore.interval.ReferenceInterval;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.TreeSet;

@Slf4j
@Getter
@Setter
@Builder
public class Matrix {

    private static ScientificNumber targetValue;
    private static final HashMap<MatrixNode, TreeSet<Body>> matrixNodeActiveBodies = new HashMap<>();
    private static final HashMap<MatrixNode, HashMap<BodyNode, TreeSet<Body>>> bodyNodeActiveBodies = new HashMap<>();

    public static void reset() {
        targetValue = null;
        passingCounter = 0;
        resetGUICache();
    }

    public static void resetGUICache() {
        matrixNodeActiveBodies.clear();
        bodyNodeActiveBodies.clear();
    }
    private int lowestProvedLapiWithinInterval;
    private int provedCount;
    @Builder.Default
    private String dbName = null;
    private boolean dbMode;
    private DbInsertService dbInsertService;
    private static int passingCounter = 0;

    // Timing
    @Builder.Default
    private long totalTimeMs = 0;
    @Builder.Default
    private long matrixMaintainTimeMs = 0;
    @Builder.Default
    private long generateHcnListTimeMs = 0;


    public void initialize() {

        Prime.initialize();
        ApiNode.initialize();
        TransitionNode.initialize();
        HcnGenerator.initialize();
        ActiveInterval.initialize();
        ReferenceInterval.initialize();
        RecorderBody.initialize();


        lowestProvedLapiWithinInterval = 1;
        provedCount = 2;

        if (dbMode) {
            dbInsertService.submit(ActiveInterval.getCurrentActiveInterval());
        }
    }

    public void initializeExperimental() {

        Prime.initialize();
        ApiNode.initialize();
        TransitionNode.initialize();
        HcnGenerator.initialize();
        ActiveInterval.initialize();
        ReferenceInterval.initialize();
        RecorderBody.initialize();

        lowestProvedLapiWithinInterval = 1;
        provedCount = 2;

        if (dbMode) {
            dbInsertService.submit(ActiveInterval.getCurrentActiveInterval());
        }
    }

    public void initializeBodyBuffer() {
        Prime.initialize();
        ApiNode.initialize();
        TransitionNode.initialize();
        HcnGenerator.initialize();
    }

    public void proveNextLapi(int intervalAdvancement) {

        int targetInterval = getLastInterval() + intervalAdvancement;
        while (getLastInterval() < targetInterval){
            Passing.processNextPassing();
            this.passingCounter++;
        }
        ActivityCenter.setProving(false);

         /*
        int targetPassingCount = passingCounter + intervalAdvancement;
        while (passingCounter < targetPassingCount){
            Passing.processNextPassing();
            this.passingCounter++;
        }
        ActivityCenter.setProving(false);
        */
    }

    public void proveNextBodyBuffer(int advancement) {
        for (int i = 0; i < advancement; i++) {
            HcnGenerator.createHcnGeneratorsForBufferBodyMode();
        }
    }


    public static ScientificNumber getTargetValue() {
        return targetValue;
    }
    public static int getPassingCounter() {
        return passingCounter;
    }
    public static int getLastInterval() {
        return ActiveInterval.getCurrentActiveInterval().getInterval();
    }
    
    public static List<Body> GUIgetBodyNodeLeftPanelBodies(BodyNode bodyNode) {
        TreeSet<Body> matrixActiveBodies = new TreeSet<>(getAllMatrixNodeBodies(bodyNode.getParentNode()));
        matrixActiveBodies.addAll(bodyNode.getDiscardedOffsprings());
        return new ArrayList<>(matrixActiveBodies);
    }

    public static List<Body> GUIgetBodyNodeRightPanelBodies(BodyNode bodyNode) {
        TreeSet<Body> bodyNodeBodies = new TreeSet<>(GUIgetActiveBodies(bodyNode));
        bodyNodeBodies.addAll(bodyNode.getDiscardedOffsprings());
        return new ArrayList<>(bodyNodeBodies);
    }

    public static TreeSet<Body> GUIgetActiveBodies(BodyNode bodyNode) {
        if (!bodyNodeActiveBodies.containsKey(bodyNode.getParentNode())) {
            bodyNodeActiveBodies.put(bodyNode.getParentNode(), new HashMap<>());
        }

        if (!bodyNodeActiveBodies.get(bodyNode.getParentNode()).containsKey(bodyNode)) {
            bodyNodeActiveBodies.get(bodyNode.getParentNode()).put(bodyNode, new TreeSet<>());
            Body walker = bodyNode.getSmallestActiveBody();
            while (walker != null) {
                bodyNodeActiveBodies.get(bodyNode.getParentNode()).get(bodyNode).add(walker);
                walker = walker.getNextActiveBody();
            }
        }

        return bodyNodeActiveBodies.get(bodyNode.getParentNode()).get(bodyNode);
    }

    public static TreeSet<Body> getAllMatrixNodeBodies(MatrixNode matrixNode) {
        if (!matrixNodeActiveBodies.containsKey(matrixNode)) {
            matrixNodeActiveBodies.put(matrixNode,  new TreeSet<>());
            BodyNode activeBodyNode = matrixNode.getSmallestActiveBodyNode();
            while (activeBodyNode != null) {
                matrixNodeActiveBodies.get(matrixNode).addAll(GUIgetActiveBodies(activeBodyNode));
                activeBodyNode = activeBodyNode.getLargerBodyNode();
            }
        }
        return matrixNodeActiveBodies.get(matrixNode);
    }

    public static List<BodyNode> GUIgetActiveBodyNodes(MatrixNode matrixNode) {
        List<BodyNode> activeBodyNodes = new ArrayList<>();
        BodyNode walker = matrixNode.getSmallestActiveBodyNode();
        while (walker != matrixNode.getLargestActiveBodyNode()) {
            activeBodyNodes.add(walker);
            walker = walker.getLargerBodyNode();
        }
        activeBodyNodes.add(matrixNode.getLargestActiveBodyNode());
        return activeBodyNodes;
    }

    public static List<ParentNodeConnection> GUIgetActivePncs(BodyNode bodyNode) {
        List<ParentNodeConnection> activePncs = new ArrayList<>();
        if (bodyNode.getSmallestActiveParentNodeConnection() == null) {
            return activePncs;
        }
        ParentNodeConnection walker = bodyNode.getSmallestActiveParentNodeConnection();
        while (walker != null) {
            activePncs.add(walker);
            if (walker == bodyNode.getLargeestActiveParentNodeConnection()) break;
            walker = walker.getNextPnc();
        }
        return activePncs;
    }

    public static List<ParentNodeConnection> GUIgetDeactivatedPncs(BodyNode bodyNode) {
        List<ParentNodeConnection> deactivatedPncs = new ArrayList<>();
        if (bodyNode.getFirstPnc() == null) {
            return deactivatedPncs;
        }
        ParentNodeConnection walker = bodyNode.getFirstPnc();
        if (bodyNode.getSmallestActiveParentNodeConnection() != null) {
            if (bodyNode.getFirstPnc() == bodyNode.getSmallestActiveParentNodeConnection()) {
                return deactivatedPncs;
            } else {
                while (walker != bodyNode.getSmallestActiveParentNodeConnection()) {
                    deactivatedPncs.add(walker);
                    walker = walker.getNextPnc();
                }
                return deactivatedPncs;
            }
        }
        if (bodyNode.getNextActiveParentNodeConnection() != null && bodyNode.getNextActiveParentNodeConnection().equals(bodyNode.getFirstPnc())) {
            return deactivatedPncs;
        }
        while (walker != null) {
            deactivatedPncs.add(walker);
            walker = walker.getNextPnc();
        }
        return deactivatedPncs;
    }
}
