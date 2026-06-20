#!/usr/bin/env python3
"""Transform scripts/seed-current-workflows.sql to match the current schema."""

import re
import sys
from pathlib import Path

SRC = Path("scripts/seed-current-workflows.sql")
DST = Path("scripts/seed-current-workflows.fixed.sql")

# Columns to DROP per table (entity no longer maps them).
# NOTE: the live JPA schema KEEPS code_nodes.{runtime,input_mapping,output_key,
# output_schema,sandbox_policy_id}; only tool_nodes and transformation_nodes
# carry columns the current entities don't map.
DROP_COLS = {
    "tool_nodes": {"input_mapping", "output_mapping"},
    "transformation_nodes": {"output_key"},
}

# Column renames per table.
# NOTE: Hibernate maps fields topP/topK to columns "topp"/"topk" (no underscore),
# so the dump's column names already match the schema — no renames needed.
RENAME_COLS = {}


def split_top_level(s: str) -> list[str]:
    """Split by commas at paren-depth 0, respecting single-quoted strings."""
    parts, buf, depth, in_str = [], [], 0, False
    i = 0
    while i < len(s):
        c = s[i]
        if in_str:
            buf.append(c)
            if c == "'":
                # SQL escapes single quote as ''
                if i + 1 < len(s) and s[i + 1] == "'":
                    buf.append(s[i + 1])
                    i += 2
                    continue
                in_str = False
        else:
            if c == "'":
                in_str = True
                buf.append(c)
            elif c == "(":
                depth += 1
                buf.append(c)
            elif c == ")":
                depth -= 1
                buf.append(c)
            elif c == "," and depth == 0:
                parts.append("".join(buf).strip())
                buf = []
            else:
                buf.append(c)
        i += 1
    if buf:
        parts.append("".join(buf).strip())
    return parts


# Matches a whole INSERT statement (possibly spanning many lines and holding
# multiple VALUES tuples). group(1)=table, group(2)=column list, group(3)=the
# VALUES body (one or more "(...)" tuples), group(4)=trailing ";".
INSERT_RE = re.compile(
    r"INSERT INTO public\.(\w+)\s*\(([^)]+)\)\s*VALUES\s*(.*?)(;)\s*$",
    re.DOTALL,
)

# Keep lo_from_bytea(...) verbatim: the LOB columns are mapped as PostgreSQL
# large objects (oid) by the @Lob entities, so lo_from_bytea is exactly the
# right way to load them. (Do NOT convert to convert_from/text.)


def split_statements(text: str) -> list[str]:
    """Split SQL into statements at ';' that are outside single-quoted strings.

    Comments and DDL ride along with the surrounding text and are emitted
    verbatim; only INSERT statements are rewritten downstream.
    """
    stmts, buf, in_str = [], [], False
    i = 0
    while i < len(text):
        c = text[i]
        buf.append(c)
        if c == "'":
            if in_str and i + 1 < len(text) and text[i + 1] == "'":
                buf.append(text[i + 1])
                i += 2
                continue
            in_str = not in_str
        elif c == ";" and not in_str:
            stmts.append("".join(buf))
            buf = []
        i += 1
    tail = "".join(buf)
    if tail:
        stmts.append(tail)
    return stmts


def split_tuples(s: str) -> list[str]:
    """Return each top-level "(...)" group (including parens) from a VALUES body."""
    tuples, depth, start, in_str = [], 0, None, False
    i = 0
    while i < len(s):
        c = s[i]
        if in_str:
            if c == "'":
                if i + 1 < len(s) and s[i + 1] == "'":
                    i += 2
                    continue
                in_str = False
        else:
            if c == "'":
                in_str = True
            elif c == "(":
                if depth == 0:
                    start = i
                depth += 1
            elif c == ")":
                depth -= 1
                if depth == 0 and start is not None:
                    tuples.append(s[start : i + 1])
                    start = None
        i += 1
    return tuples


def transform_statement(stmt: str) -> str:
    """Rewrite an INSERT statement to match the live schema; pass others through."""
    if "INSERT INTO public." not in stmt:
        return stmt

    # Preserve leading whitespace/comments, operate on the INSERT itself.
    m = INSERT_RE.search(stmt)
    if not m:
        return stmt

    table = m.group(1)
    drop = DROP_COLS.get(table, set())
    rename = RENAME_COLS.get(table, {})
    if not drop and not rename:
        return stmt  # nothing to change for this table

    cols = [c.strip() for c in m.group(2).split(",")]
    keep_idx = [i for i, c in enumerate(cols) if c not in drop]
    new_cols = [rename.get(cols[i], cols[i]) for i in keep_idx]

    new_tuples = []
    for tup in split_tuples(m.group(3)):
        vals = split_top_level(tup[1:-1])  # strip outer parens
        if len(vals) != len(cols):
            return stmt  # parsing mismatch; leave untouched to stay safe
        new_tuples.append("(" + ", ".join(vals[i] for i in keep_idx) + ")")

    prefix = stmt[: m.start()]
    rewritten = (
        f"INSERT INTO public.{table} ({', '.join(new_cols)}) VALUES "
        + ", ".join(new_tuples)
        + ";"
    )
    return prefix + rewritten + "\n"


def main():
    text = SRC.read_text()
    out = "".join(transform_statement(s) for s in split_statements(text))
    DST.write_text(out)
    print(f"Wrote {DST} ({out.count(chr(10))} lines)")


if __name__ == "__main__":
    main()
