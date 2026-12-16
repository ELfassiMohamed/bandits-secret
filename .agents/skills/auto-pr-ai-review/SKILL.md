---
name: auto-pr-ai-review
description: GitHub Actions workflow template that automatically creates a Pull Request on branch push and runs an AI code review via OpenRouter.
---

# Automatic Pull Request & AI Review Workflow

Use this template when setting up a GitHub Actions workflow (`.github/workflows/auto-pr.yml`) that:
1. Automatically opens a Pull Request against the default branch whenever a non-main/master branch is pushed.
2. Runs an AI code review script (`.github/scripts/ai_review.py`) using OpenRouter.

## Workflow Template

```yaml
name: Automatic Pull Request & AI Review

on:
  push:
    branches-ignore:
      - master
      - main

permissions:
  contents: write
  pull-requests: write
  issues: write

jobs:
  auto-pr-and-review:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout Code
        uses: actions/checkout@v4
        with:
          fetch-depth: 0

      - name: Create or Find Pull Request
        id: pr_step
        run: |
          DEFAULT_BRANCH="${{ github.event.repository.default_branch }}"
          echo "Default branch: $DEFAULT_BRANCH"

          # Attempt to create the PR if it does not already exist
          gh pr create \
            --base "$DEFAULT_BRANCH" \
            --head "${GITHUB_REF_NAME}" \
            --title "Auto PR: ${GITHUB_REF_NAME}" \
            --body "Automated pull request generated from branch \`${GITHUB_REF_NAME}\`." || true

          # Retrieve the PR number
          PR_NUM=$(gh pr view "${GITHUB_REF_NAME}" --json number --jq .number || true)
          echo "PR Number resolved: $PR_NUM"

          if [ -z "$PR_NUM" ] || [ "$PR_NUM" = "null" ]; then
            echo "::error::Could not find or create a Pull Request for branch ${GITHUB_REF_NAME}."
            exit 1
          fi

          echo "pr_number=$PR_NUM" >> "$GITHUB_OUTPUT"
          echo "default_branch=$DEFAULT_BRANCH" >> "$GITHUB_OUTPUT"
        env:
          GH_TOKEN: ${{ secrets.GITHUB_TOKEN }}

      - name: Set up Python
        uses: actions/setup-python@v5
        with:
          python-version: '3.11'

      - name: Install dependencies
        run: pip install requests

      - name: Run AI Review
        env:
          OPENROUTER_API_KEY: ${{ secrets.OPENROUTER_API_KEY || secrets.OPEN_ROUTER_KEY }}
          GH_TOKEN: ${{ secrets.GITHUB_TOKEN }}
          PR_NUMBER: ${{ steps.pr_step.outputs.pr_number }}
          REPO: ${{ github.repository }}
          BASE_SHA: origin/${{ steps.pr_step.outputs.default_branch }}
          HEAD_SHA: ${{ github.sha }}
          AI_MODEL: "nvidia/nemotron-3.5-super-vl:free"
        run: python .github/scripts/ai_review.py
```

## Required Secrets
- `GITHUB_TOKEN` (provided automatically by GitHub Actions)
- `OPENROUTER_API_KEY` (or `OPEN_ROUTER_KEY`) for the OpenRouter API
