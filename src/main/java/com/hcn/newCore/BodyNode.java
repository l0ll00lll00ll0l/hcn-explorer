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
        if (parentNode.getSmallestActiveBodyNode().bodyNodeId > bodyNodeId) {return false;}
        if (isNextPncAllowed()) {
            return true;
        }

        ParentNodeConnection parentNodeConnection = smallestActiveParentNodeConnection;
        while (parentNodeConnection != null) {
            if (parentNodeConnection.isExtendable()) {return true;}
            parentNodeConnection = parentNodeConnection.getNextPnc();
        }

        return nextActiveParentNodeConnection.getPrevPnc().isExtendable();
    }

    public boolean isNextPncAllowed() {
        if (parentNode.getPrevMatrixNode() == null) {return false;}
        if (parentNode.getSmallestActiveBodyNode().bodyNodeId > bodyNodeId) {return false;}
        if (nextActiveParentNodeConnection == null) {return true;}
        if (smallestActiveBody == null) {return true;}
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

    public void deletePcnConnection(ParentNodeConnection parentNodeConnection) {
        offSpringPncs.remove(parentNodeConnection);
        if (offSpringPncs.isEmpty() && parentNode.getSmallestActiveBodyNode().equals(this)) {
            parentNode.setSmallestActiveBodyNode(largerBodyNode);
        }
    }

}
