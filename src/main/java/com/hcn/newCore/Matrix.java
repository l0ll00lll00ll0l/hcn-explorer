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
import java.util.TreeMap;
import java.util.TreeSet;

@Slf4j
@Getter
@Setter
@Builder
public class Matrix {

    private static int pollBodyCounter = 0;

    public static void reset() {
        passingCounter = 0;
        pollBodyCounter = 0;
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

    public static int getPassingCounter() {return passingCounter;}
    public static void increasePollBodyCounter() {pollBodyCounter++;}
    public int getPollBodyCounter() {return pollBodyCounter;}
    public static int getLastInterval() {return ActiveInterval.getCurrentActiveInterval().getInterval();}
    
    public static List<Body> GUIgetBodyNodeLeftPanelBodies(BodyNode bodyNode) {
        TreeSet<Body> matrixActiveBodies = new TreeSet<>(getAllMatrixNodeBodies(bodyNode.getParentNode()));
        matrixActiveBodies.addAll(bodyNode.getDiscardedOffsprings());
        return new ArrayList<>(matrixActiveBodies);
    }

    public static List<Body> GUIgetBodyNodeRightPanelBodies(BodyNode bodyNode) {
        TreeSet<Body> bodyNodeBodies = new TreeSet<>(bodyNode.getActiveBodies());
        if (bodyNode.getSmallestActiveBody() != null) {
            bodyNode.getDiscardedOffsprings().forEach(discardedOffspring -> {
                if (discardedOffspring.getValue().isBiggerThan(bodyNode.getSmallestActiveBody().getValue())) {
                    bodyNodeBodies.add(discardedOffspring);
                }
            });
        }
        return new ArrayList<>(bodyNodeBodies);
    }

    public static List<Body> GUIgetBodyNodeRightPanelDeactBodies(BodyNode bodyNode) {
        TreeSet<Body> bodyNodeBodies = new TreeSet<>(bodyNode.getDeactivatedBodies());
        if (bodyNode.getSmallestActiveBody() != null) {
            bodyNode.getDiscardedOffsprings().forEach(discardedOffspring -> {
                if (discardedOffspring.getValue().isNotBiggerThan(bodyNode.getSmallestActiveBody().getValue())) {
                    bodyNodeBodies.add(discardedOffspring);
                }
            });
        } else {
            bodyNodeBodies.addAll(bodyNode.getDiscardedOffsprings());
        }
        return new ArrayList<>(bodyNodeBodies);
    }

    public static TreeSet<Body> getAllMatrixNodeBodies(MatrixNode matrixNode) {
        TreeSet<Body> result = new TreeSet<>();

        for (BodyNode activeBodyNode : getDeactivatedBodyNodes(matrixNode)) {
            result.addAll(activeBodyNode.getActiveBodies());
            result.addAll(activeBodyNode.getDeactivatedBodies());
        }
        for (BodyNode activeBodyNode : getProvidingOnlyBodyNodes(matrixNode)) {
            result.addAll(activeBodyNode.getActiveBodies());
            result.addAll(activeBodyNode.getDeactivatedBodies());
        }
        for (BodyNode activeBodyNode : getExtendableBodyNodes(matrixNode)) {
            result.addAll(activeBodyNode.getActiveBodies());
            result.addAll(activeBodyNode.getDeactivatedBodies());
        }

        return result;
    }

    public static List<ParentNodeConnection> GUIgetActivePncs(BodyNode bodyNode) {
        List<ParentNodeConnection> activePncs = new ArrayList<>();
        if (bodyNode.getSmallestActiveParentNodeConnection() == null) {
            return activePncs;
        }
        ParentNodeConnection walker = bodyNode.getSmallestActiveParentNodeConnection();
        while (walker != null) {
            activePncs.add(walker);
            if (walker == bodyNode.getLargestActiveParentNodeConnection()) break;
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

    public static List<BodyNode> getDeactivatedBodyNodes(MatrixNode matrixNode) {
        List<BodyNode> deactivatedBodies = new ArrayList<>();
        if (matrixNode.getSmallestProviderBodyNode().getSmallerBodyNode() == null) {
            return deactivatedBodies;
        }
        BodyNode deactivatedBodyNode = matrixNode.getSmallestProviderBodyNode().getSmallerBodyNode();
        while (deactivatedBodyNode != null) {
            deactivatedBodies.add(deactivatedBodyNode);
            deactivatedBodyNode = deactivatedBodyNode.getSmallerBodyNode();
        }
        return deactivatedBodies;
    }

    public static List<BodyNode> getProvidingOnlyBodyNodes(MatrixNode matrixNode) {
        List<BodyNode> providingOnlyBodyNodes = new ArrayList<>();

        if (matrixNode.getSmallestExtendableBodyNode() == null) {
            BodyNode providingOnlyBodyNode = matrixNode.getSmallestProviderBodyNode();
            while (providingOnlyBodyNode != matrixNode.getNextBodyNode()) {
                providingOnlyBodyNodes.add(providingOnlyBodyNode);
                providingOnlyBodyNode = providingOnlyBodyNode.getLargerBodyNode();
            }
            return providingOnlyBodyNodes;
        } else {
            if (matrixNode.getSmallestExtendableBodyNode().equals(matrixNode.getSmallestProviderBodyNode())) {
                return providingOnlyBodyNodes;
            } else {
                BodyNode providingOnlyBodyNode = matrixNode.getSmallestProviderBodyNode();
                while (!providingOnlyBodyNode.equals(matrixNode.getSmallestExtendableBodyNode())) {
                    providingOnlyBodyNodes.add(providingOnlyBodyNode);
                    providingOnlyBodyNode = providingOnlyBodyNode.getLargerBodyNode();
                }
                return providingOnlyBodyNodes;
            }
        }
    }

    public static List<BodyNode> getExtendableBodyNodes(MatrixNode matrixNode) {
        List<BodyNode> extendableBodyNodes = new ArrayList<>();
        if (matrixNode.getSmallestExtendableBodyNode() == null) {return extendableBodyNodes;}
        BodyNode extendableBodyNode = matrixNode.getSmallestExtendableBodyNode();
        while (extendableBodyNode != matrixNode.getNextBodyNode()) {
            extendableBodyNodes.add(extendableBodyNode);
            extendableBodyNode = extendableBodyNode.getLargerBodyNode();
        }
        return extendableBodyNodes;
    }

    public static TreeMap<Integer, Boolean> getOffspringMap(Body body) {
        TreeMap<Integer, Boolean> offspringMap = new TreeMap<>();

        body.getSuperiorOffSprings().forEach(offspring -> {
            offspringMap.put(offspring.getBodyNode().getBodyNodeId(), true);
        });
        body.getDiscardedOffSprings().forEach(offspring -> {
            offspringMap.put(offspring.getBodyNode().getBodyNodeId(), false);
        });
        return offspringMap;
    }
}
