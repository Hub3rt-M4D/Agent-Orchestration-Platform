# syntax=docker/dockerfile:1
# ─────────────────────────────────────────────────────────────────────────────
# GitLab MCP server — imagen pre-construida (sin descargas npm en runtime).
# supergateway envuelve el server MCP (stdio) y lo expone como StreamableHTTP
# en :3001/mcp.
#
# NOTA: @modelcontextprotocol/server-gitlab está DEPRECADO upstream
# (último release 2025-04-25, "Package no longer supported"). Se fija aquí para
# preservar el comportamiento actual; planear migración al MCP oficial de GitLab.
# ─────────────────────────────────────────────────────────────────────────────
FROM node:22-alpine

# Versiones fijadas para reproducibilidad.
ARG SUPERGATEWAY_VERSION=3.4.3
ARG SERVER_GITLAB_VERSION=2025.4.25

# Instala ambos paquetes globalmente en build → no hay npx ni red en el arranque.
RUN npm install -g \
      supergateway@${SUPERGATEWAY_VERSION} \
      @modelcontextprotocol/server-gitlab@${SERVER_GITLAB_VERSION} \
  && npm cache clean --force

ENV GITLAB_API_URL=https://gitlab.com/api/v4

EXPOSE 3001

# Binarios instalados globalmente (supergateway / mcp-server-gitlab) → sin npx.
CMD ["supergateway", \
     "--stdio", "mcp-server-gitlab", \
     "--port", "3001", \
     "--outputTransport", "streamableHttp", \
     "--streamableHttpPath", "/mcp"]
