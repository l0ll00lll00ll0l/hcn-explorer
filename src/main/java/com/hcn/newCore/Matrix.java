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
import java.util.List;
import java.util.TreeSet;

@Slf4j
@Getter
@Setter
@Builder
public class Matrix {

    private static ScientificNumber targetValue;


    public static void reset() {
        targetValue = null;
        passingCounter = 0;
        resetGUICache();
    }

    public static void resetGUICache() {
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
        TreeSet<Body> result = new TreeSet<>();
        Body walker = bodyNode.getSmallestActiveBody();
        while (walker != null) {
            result.add(walker);
            walker = walker.getNextActiveBody();
        }
        return result;
    }

    public static TreeSet<Body> getAllMatrixNodeBodies(MatrixNode matrixNode) {
        TreeSet<Body> result = new TreeSet<>();
        BodyNode activeBodyNode = matrixNode.getSmallestExtendableBodyNode();
        while (activeBodyNode != null) {
            result.addAll(GUIgetActiveBodies(activeBodyNode));
            activeBodyNode = activeBodyNode.getLargerBodyNode();
        }
        return result;
    }

    public static List<BodyNode> GUIgetExtendableBodyNodes(MatrixNode matrixNode) {
        //log.info("GUIgetExtendableBodyNodes {}", matrixNode.getSmallestExtendableBodyNode());
        List<BodyNode> activeBodyNodes = new ArrayList<>();
        if (matrixNode.getSmallestExtendableBodyNode() == null) {
            //log.info("GUIgetExtendableBodyNodes {}", matrixNode.getSmallestExtendableBodyNode());
            return activeBodyNodes;
        }
        BodyNode walker = matrixNode.getSmallestExtendableBodyNode();
        while (walker != matrixNode.getLargestExtendableBodyNode()) {
            activeBodyNodes.add(walker);
            walker = walker.getLargerBodyNode();
        }
        activeBodyNodes.add(matrixNode.getLargestExtendableBodyNode());
        return activeBodyNodes;
    }

    public static List<BodyNode> GUIgetProviderBodyNodes(MatrixNode matrixNode) {
        List<BodyNode> providerBodyNodes = new ArrayList<>();

        if (matrixNode.getSmallestProviderBodyNode().equals(matrixNode.getSmallestExtendableBodyNode())) {
            return providerBodyNodes;
        }

        if (matrixNode.getSmallestExtendableBodyNode() == null) {
            BodyNode walker = matrixNode.getSmallestProviderBodyNode();
            while (walker != matrixNode.getNextBodyNode()) {
                providerBodyNodes.add(walker);
                walker = walker.getLargerBodyNode();
            }
            return providerBodyNodes;
        } else {
            //log.info("matrixNode: {}", matrixNode);
            //log.info("matrixNode.getSmallestExtendableBodyNode(): {}", matrixNode.getSmallestExtendableBodyNode());
            //log.info("matrixNode.getSmallestProviderBodyNode(): {}", matrixNode.getSmallestProviderBodyNode());
            BodyNode walker = matrixNode.getSmallestProviderBodyNode();
            while (walker != matrixNode.getSmallestExtendableBodyNode()) {
                providerBodyNodes.add(walker);
                walker = walker.getLargerBodyNode();
            }
            return providerBodyNodes;
        }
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
