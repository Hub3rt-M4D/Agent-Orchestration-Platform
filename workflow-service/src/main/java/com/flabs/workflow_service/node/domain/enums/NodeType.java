package com.flabs.workflow_service.node.domain.enums;


//El service de nodo recibe el type de nodo como parametro para usar el constructor especifico
public enum NodeType {
    AI_NODE,
    HUMAN_IN_THE_LOOP_NODE,
    TRIGGER_NODE,
    TRANSFORMATION_NODE,
    TOOL_NODE,
    INTERNAL_TOOL_NODE,
    CODE_NODE,
    RAG_NODE,
    DECISION_NODE,
    PARALLEL_EXECUTION_NODE,
}
