package com.hcn.newCore;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Getter
@Setter
@Builder
@Slf4j
public class BodyNode {

    private MatrixNode parentNode;
    private int bodyNodeId;
    @Builder.Default
    private BodyNode smallerBodyNode = null;
    @Builder.Default
    private BodyNode largerBodyNode = null;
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
    private ParentNodeConnection largestActiveParentNodeConnection = null;
    @Builder.Default
    private ParentNodeConnection nextActiveParentNodeConnection = null;
    private Body firstActiveBody;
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

    public List<Body> getDeactivatedBodies() {
        List<Body> deactivatedBodies = new ArrayList<>();
        if (smallestActiveBody == firstActiveBody) {
            return deactivatedBodies;
        }
        Body walker = firstActiveBody;


        while (walker != null && !walker.equals(smallestActiveBody)) {
            deactivatedBodies.add(walker);
            walker = walker.getNextActiveBody();
        }

        return deactivatedBodies;
    }
    public List<Body> getActiveBodies() {
        List<Body> activeBodies = new ArrayList<>();

        Body walker = smallestActiveBody;

        while (walker != null) {
            activeBodies.add(walker);
            walker = walker.getNextActiveBody();
        }
        return activeBodies;
    }

    public boolean isExtendable() {
        if (parentNode.getPrevMatrixNode() == null) {return false;}
        if (parentNode.getSmallestExtendableBodyNode().bodyNodeId > bodyNodeId) {return false;}
        if (hasBodyNodeExceededExtensionLimit()) {return false;}
        if (isNextPncAllowed()) {return true;}

        ParentNodeConnection parentNodeConnection = smallestActiveParentNodeConnection;
        while (parentNodeConnection != null) {
            if (parentNodeConnection.isExtendable()) {return true;}
            parentNodeConnection = parentNodeConnection.getNextPnc();
        }

        return nextActiveParentNodeConnection.getPrevPnc().isExtendable();
    }

    public boolean hasBodyNodeExceededExtensionLimit() {
        Optional<ScientificNumber> extensionLimit = getExtensionLimit();
        if (extensionLimit.isPresent() && parentNode.getValueLimit().isBiggerThan(extensionLimit.get())) {return true;}
        return false;
    }

    public Optional<ScientificNumber> getExtensionLimit() {
        if (largestActiveBody != null && largestActiveBody.getParent() != null && largerBodyNode != null) {
            return Optional.of(largestActiveBody.getParent().getValue().multiply(largerBodyNode.value));
        }
        return Optional.empty();
    }

    public boolean isNextPncAllowed() {
        if (parentNode.getPrevMatrixNode() == null) {return false;}
        if (parentNode.getSmallestExtendableBodyNode().bodyNodeId > bodyNodeId) {return false;}
        if (nextActiveParentNodeConnection == null) {return true;}
        if (smallestActiveBody == null) {return true;}
        return nextActiveParentNodeConnection.getPrevPnc().isHasActiveOffspring();
    }

    public List<Body> generateBodiesForBodyNode(ScientificNumber valueLimit) {
        List<Body> generatedBodies = new ArrayList<>();
        if (isNextPncAllowed()) {
            largestActiveParentNodeConnection.attemptNextPnc(valueLimit, generatedBodies);
        }
        ParentNodeConnection pnc = smallestActiveParentNodeConnection;
        while (pnc != null && pnc.getLimitBody() != null) {
            pnc.generateBodies(valueLimit, generatedBodies);
            pnc = pnc.getNextPnc();
        }
        return generatedBodies;
    }

    public void deactivate() {
        if (this.equals(parentNode.getSmallestExtendableBodyNode())) {parentNode.setSmallestExtendableBodyNode(largerBodyNode);}
        if (offSpringPncs.isEmpty()) {
            if (this.equals(parentNode.getSmallestProviderBodyNode())) {
                ParentNodeConnection activePnc = parentNode.getSmallestProviderBodyNode().getSmallestActiveParentNodeConnection();
                while (activePnc != null) {
                    activePnc.getParentBodyProvider().getOffSpringPncs().remove(activePnc);
                    activePnc = activePnc.getNextPnc();
                }
                if (parentNode.getSmallestProviderBodyNode().getNextActiveParentNodeConnection() != null) {
                    parentNode.getSmallestProviderBodyNode().getNextActiveParentNodeConnection().getParentBodyProvider().getOffSpringPncs()
                            .remove(parentNode.getSmallestProviderBodyNode().getNextActiveParentNodeConnection());
                }
                parentNode.setSmallestProviderBodyNode(largerBodyNode);
            }
        }
    }
}
