import argparse
import json
import os
import re
import subprocess
import sys


def has_current_verdict(reviews, *, author, reviewer, head):
    if reviewer.casefold() == author.casefold():
        return False
    for review in reversed(reviews):
        login = (review["user"] or {}).get("login", "")
        if login.casefold() != reviewer.casefold():
            continue
        if review["state"] not in {"APPROVED", "CHANGES_REQUESTED", "DISMISSED"}:
            continue
        if review["state"] != "APPROVED" or review["commit_id"] != head:
            return False
        lines = (review["body"] or "").strip().splitlines()
        verdicts = [
            index for index, line in enumerate(lines)
            if line.startswith("CV-01:")
        ]
        if len(verdicts) != 1:
            return False
        index = verdicts[0]
        return lines[index].strip() in {"CV-01: PASS", "CV-01: N/A"} and bool(
            "\n".join(lines[index + 1:]).strip()
        )
    return False


def reviewed_head(api, repo, number, reviewer):
    endpoint = f"repos/{repo}/pulls/{number}"
    pull = api(endpoint)
    if pull["state"] != "open":
        return None
    head = pull["head"]["sha"]
    pages = api(f"{endpoint}/reviews?per_page=100", "--paginate", "--slurp")
    reviews = [review for page in pages for review in page]
    if not has_current_verdict(reviews, author=pull["user"]["login"], reviewer=reviewer, head=head):
        return None
    current = api(endpoint)
    return head if current["state"] == "open" and current["head"]["sha"] == head else None


def github_api(endpoint, *flags):
    return json.loads(subprocess.check_output(
        ["gh", "api", "--hostname", "github.com", *flags, endpoint], text=True
    ))


def main():
    parser = argparse.ArgumentParser(description="Print the PR head with a current CV-01 approval.")
    parser.add_argument("repo", metavar="OWNER/REPO")
    parser.add_argument("number", type=int)
    parser.add_argument("--reviewer", required=True, help="GitHub login selected by the merge operator")
    args = parser.parse_args()
    if not re.fullmatch(r"[A-Za-z0-9-]+/[A-Za-z0-9_.-]+", args.repo) or args.number < 1:
        parser.error("Use OWNER/REPO and a positive pull request number.")
    if not os.environ.get("GH_TOKEN"):
        parser.error("Set GH_TOKEN explicitly for the target GitHub account.")
    try:
        head = reviewed_head(github_api, args.repo, args.number, args.reviewer)
    except (OSError, subprocess.CalledProcessError, ValueError) as error:
        sys.exit(f"Cannot read GitHub review evidence: {error}")
    if head is None:
        sys.exit("No current CV-01 approval from the selected independent reviewer on an open PR.")
    print(head)


if __name__ == "__main__":
    main()
