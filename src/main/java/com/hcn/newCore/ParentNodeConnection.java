package com.hcn.newCore;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Builder
@Slf4j
public class ParentNodeConnection {

    private final BodyNode localNode;
    private final BodyNode parentBodyProvider;
    private final ParentNodeConnection prevPnc;
    private Body limitBody;
    @Builder.Default
    private ParentNodeConnection nextPnc = null;

    public List<Body> generateBodiesForBodyNode(ScientificNumber factorLimit) {
        List<Body> generatedBodies = new ArrayList<>();

        log.debug("generateBodiesForBodyNode: localNode: {}, parentBodyProvider: {}", localNode, parentBodyProvider);
        if (limitBody.getNextActiveBody() != null) {

        }

        if (nextPnc == null) {
            attemptCreateNextPnc(factorLimit, generatedBodies);
        }

        if (limitBody.getNextActiveBody() == null) {
            localNode.setSmallestActiveParentNodeConnection(nextPnc);
        }

        if (nextPnc != null) {
            generatedBodies.addAll(nextPnc.generateBodiesForBodyNode(factorLimit));
        }
        return generatedBodies;
    }

    private void attemptCreateNextPnc(ScientificNumber factorLimit, List<Body> generatedBodies) {
        if (parentBodyProvider.getLargerBodyNode() != null) {
            if (parentBodyProvider.getLargerBodyNode().getSmallestActiveBody() != null){
                ScientificNumber joiningFactor = parentBodyProvider.getLargerBodyNode().getSmallestActiveBody().getFactor()
                        .multiply(parentBodyProvider.getLargerBodyNode().getFactor());
                if (joiningFactor.isNotBiggerThan(factorLimit)) {
                    nextPnc = ParentNodeConnection.builder().localNode(localNode).parentBodyProvider(parentBodyProvider.getLargerBodyNode()).prevPnc(this).build();
                    nextPnc.setLimitBody(localNode.createBody(nextPnc.parentBodyProvider.getSmallestActiveBody()));
                    generatedBodies.add(nextPnc.limitBody);
                    localNode.setLargeestActiveParentNodeConnection(nextPnc);
                }
            }
        }
    }

    public boolean isExtendable() {
        return limitBody.getNextActiveBody() != null || (nextPnc != null && nextPnc.isExtendable());
    }
}
