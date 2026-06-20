package com.flabs.execution_service.runtime.factory;

import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.google.adk.agents.BaseAgent;

public interface CompiledNodeAdkFactory {

    CompiledNodeType nodeType();

    BaseAgent create(CompiledNode node, NodeAgentFactoryContext context);
}

