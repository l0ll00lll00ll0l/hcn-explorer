package com.hcn.newCore;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Getter
@Setter
@Builder
@Slf4j
public class BodyNode {

    private MatrixNode parentNode;
    private int bodyNodeId;
    private BodyNode smallerBodyNode;
    private BodyNode largerBodyNode;
    private ScientificNumber value;
    private ScientificNumber factor;
    @Builder.Default
    private Integer tempId = null;
    private final List<Body> discardedOffsprings = new ArrayList<>();
    @Builder.Default
    private ParentNodeConnection firstPnc = null;
    @Builder.Default
    private ParentNodeConnection smallestActiveParentNodeConnection = null;
    @Builder.Default
    private ParentNodeConnection largeestActiveParentNodeConnection = null;
    @Builder.Default
    private ParentNodeConnection nextActiveParentNodeConnection = null;
    @Builder.Default
    private Body joiningParentBody = null;
    private Body smallestActiveBody;
    private Body largestActiveBody;
    private final List<ParentNodeConnection> offSpringPncs = new ArrayList<>();

    @Override
    public String toString() {
        if (parentNode instanceof ApiNode) {return "p" + parentNode.getFirstPrime().getIndex() + "^" + bodyNodeId;}
        else {return "t" + bodyNodeId;}
    }

    public int getActiveOffspringCounter() {
        Body walker = smallestActiveBody;
        int counter = 0;
        while (walker != null) {
            counter++;
            walker = walker.getNextActiveBody();
        }
        return counter;
    }

    public boolean isExtendable() {

        if (parentNode.getPrevMatrixNode() == null) {return false;}
        if (parentNode.getLargestActiveBodyNode().equals(this)) {return true;}

        ParentNodeConnection parentNodeConnection = smallestActiveParentNodeConnection;
        while (parentNodeConnection != null) {
            if (parentNodeConnection.isExtendable()) {return true;}
            parentNodeConnection = parentNodeConnection.getNextPnc();
        }

        if (largeestActiveParentNodeConnection == null) {
            return nextActiveParentNodeConnection.getPrevPnc().isHasActiveOffspring();
        } else {
            return largeestActiveParentNodeConnection.isHasActiveOffspring();
        }
    }

    public boolean isNextPncAllowed() {
        if (parentNode.getPrevMatrixNode() == null) {return false;}
        if (parentNode.getSmallestActiveBodyNode().bodyNodeId > bodyNodeId) {return false;}
        if (nextActiveParentNodeConnection == null) {return true;}
        return nextActiveParentNodeConnection.getPrevPnc().isHasActiveOffspring();
    }

    public List<Body> generateBodiesForBodyNode(ScientificNumber valueLimit) {
        List<Body> generatedBodies = new ArrayList<>();
        if (isNextPncAllowed()) {
            largeestActiveParentNodeConnection.attemptNextPnc(valueLimit, generatedBodies);
        }

        ParentNodeConnection pnc = smallestActiveParentNodeConnection;
        while (pnc != null && pnc.getLimitBody() != null) {
            pnc.generateBodies(valueLimit, generatedBodies);
            pnc = pnc.getNextPnc();
        }
        return generatedBodies;
    }

    private ParentNodeConnection getSmallestPcnWithActiveBody() {
        ParentNodeConnection walker = smallestActiveParentNodeConnection;
        while (walker != null) {
            if (walker.isHasActiveOffspring()) {
                return walker;
            }
            walker = walker.getNextPnc();
        }
        return null;
    }

    public List<Body> GUIgetActiveBodies(){
        List<Body> activeBodies = new ArrayList<>();
        Body walker = smallestActiveBody;
        while (walker != null) {
            activeBodies.add(walker);
            walker = walker.getNextActiveBody();
        }
        return activeBodies;
    }

    public ScientificNumber calculateJoiningValue() {
        return  joiningParentBody.getValue().multiply(value);
    }

    public void deletePcnConnection(ParentNodeConnection parentNodeConnection) {
        offSpringPncs.remove(parentNodeConnection);
        if (offSpringPncs.isEmpty() && parentNode.getSmallestActiveBodyNode().equals(this)) {
            parentNode.setSmallestActiveBodyNode(largerBodyNode);
        }
    }

    public List<ParentNodeConnection> GUIgetActivePncs() {
        List<ParentNodeConnection> activePncs = new ArrayList<>();
        if (smallestActiveParentNodeConnection == null) {
            return activePncs;
        }
        ParentNodeConnection walker = smallestActiveParentNodeConnection;
        while (walker != null) {
            activePncs.add(walker);
            if (walker == largeestActiveParentNodeConnection) break;
            walker = walker.getNextPnc();
        }
        return activePncs;
    }

    public List<ParentNodeConnection> GUIgetDeactivatedPncs() {
        List<ParentNodeConnection> deactivatedPncs = new ArrayList<>();
        if (firstPnc == null) {
            return deactivatedPncs;
        }

        ParentNodeConnection walker = firstPnc;
        if (smallestActiveParentNodeConnection != null) {
            if (firstPnc == smallestActiveParentNodeConnection) {
                return deactivatedPncs;
            } else {
                while (walker != smallestActiveParentNodeConnection) {
                    deactivatedPncs.add(walker);
                    walker = walker.getNextPnc();
                }
                return deactivatedPncs;
            }
        }

        if (nextActiveParentNodeConnection != null && nextActiveParentNodeConnection.equals(firstPnc)) {
            return deactivatedPncs;
        }

        while (walker != null ) {
            deactivatedPncs.add(walker);
            walker = walker.getNextPnc();
        }
        return deactivatedPncs;
    }
}
