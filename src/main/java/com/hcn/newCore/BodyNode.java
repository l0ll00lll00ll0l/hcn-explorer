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
    private Body bodyNodeLimitBody;
    @Builder.Default
    private int activeOffspringCounter = 0;
    @Builder.Default
    private Body lastActiveBody = null;

    public void increaseActiveOffspringCounter() {activeOffspringCounter++;}
    public void decreaseActiveOffspringCounter() {
        activeOffspringCounter--;
        if (activeOffspringCounter == 0) {
            deactivate();
        }
    }

    @Override
    public String toString() {
        if (parentNode instanceof ApiNode) {return "p" + parentNode.getFirstPrime().getIndex() + "^" + bodyNodeId;}
        else {return "t" + bodyNodeId;}
    }

    public boolean hasBodyNodeExceededExtensionLimit() {
        Optional<ScientificNumber> extensionLimit = getExtensionLimit();
        if (extensionLimit.isPresent() && parentNode.getValueLimit().isBiggerThan(extensionLimit.get())) {return true;}
        return false;
    }

    public Optional<ScientificNumber> getExtensionLimit() {
        if (parentNode instanceof ApiNode) {
            if (lastActiveBody != null) {
                return Optional.of(lastActiveBody.getValue().multiply(parentNode.getFirstPrime().getValue()));
            }
        }

        return Optional.empty();
    }


    public List<Body> generateBodiesForBodyNode(ScientificNumber valueLimit) {
        List<Body> generatedBodies = new ArrayList<>();
        Body parent = bodyNodeLimitBody.getParent().getNextActiveBody();
        ScientificNumber extensionLimit = valueLimit.divide(value);
        while (parent != null && parent.getValue().isNotBiggerThan(extensionLimit)) {
            if (parent.isExtendable()) {
                if (parent.getBodyNode().parentNode.isParentBodyNodeIsSuitableForBodyNode(parent.getBodyNode(), this)) {
                    generatedBodies.add(createBody(parent));
                } else {
                    createBody(parent);
                    parent.getDiscardedOffSprings().add(this);
                    parent.deactivate();
                }
            }

            parent = parent.getNextActiveBody();
        }
        return generatedBodies;
    }

    public Body createBody(Body parentBody) {
        bodyNodeLimitBody = Body.builder().bodyNode(this).parent(parentBody)
                .value(value.multiply(parentBody.getValue()))
                .factor(factor.multiply(parentBody.getFactor())).build();
        return bodyNodeLimitBody;
    }

    public void deactivate() {
        if (this.equals(parentNode.getSmallestExtendableBodyNode())) {
            log.debug("smallest extendable body node shifted: {}", this);
            parentNode.setSmallestExtendableBodyNode(largerBodyNode);
        }
        if (this.equals(parentNode.getSmallestProviderBodyNode())) {
            log.debug("smallest provider body node shifted: {}", this);
            parentNode.setSmallestProviderBodyNode(largerBodyNode);
        }
    }
}
