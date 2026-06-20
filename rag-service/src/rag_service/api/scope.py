"""FastAPI dependency that builds a ViewerScope from request headers.

The gateway / auth-service is responsible for populating these headers
from the authenticated user's profile. rag-service trusts them and does
not validate JWTs itself — see [[project-rbac-division]] for the
architectural split.

Header contract:
  X-User-Office:              required, e.g. "monterrey-hq"
  X-User-Department:          required, e.g. "credit"
  X-User-Max-Classification:  required, one of public|internal|confidential|restricted
  X-User-Groups:              optional, comma-separated, e.g. "fraud-team,credit-leadership"

When any required header is missing (or classification is invalid),
the dependency returns 422 with a clear message so the gateway team
sees the contract violation immediately during integration.
"""

from __future__ import annotations

from fastapi import Header, HTTPException, status

from rag_service.storage.base import Classification, ViewerScope


async def get_viewer_scope(
    x_user_office: str | None = Header(default=None),
    x_user_department: str | None = Header(default=None),
    x_user_max_classification: str | None = Header(default=None),
    x_user_groups: str | None = Header(default=None),
) -> ViewerScope:
    missing = [
        name
        for name, value in (
            ("X-User-Office", x_user_office),
            ("X-User-Department", x_user_department),
            ("X-User-Max-Classification", x_user_max_classification),
        )
        if not value or not value.strip()
    ]
    if missing:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_CONTENT,
            detail=f"Missing required viewer-scope header(s): {', '.join(missing)}",
        )

    try:
        Classification.parse(x_user_max_classification or "")
    except ValueError as e:
        raise HTTPException(
            status_code=status.HTTP_422_UNPROCESSABLE_CONTENT,
            detail=f"X-User-Max-Classification invalid: {e}",
        ) from e

    groups = (
        tuple(g.strip() for g in x_user_groups.split(",") if g.strip())
        if x_user_groups
        else ()
    )

    # mypy / type-narrowing: the missing-check above guarantees these are non-None.
    assert x_user_office is not None
    assert x_user_department is not None
    assert x_user_max_classification is not None

    return ViewerScope(
        office=x_user_office.strip(),
        department=x_user_department.strip(),
        groups=groups,
        max_classification=x_user_max_classification.strip().lower(),
    )
