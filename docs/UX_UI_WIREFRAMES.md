# NOVA AI — Low-Fidelity UX Wireframes

**Status:** Draft for owner review  
**Design direction:** Dark Premium Productivity Workspace  
**Visual personality:** Futuristic + Premium Minimal  
**Accent:** Electric Violet + Cyan  
**Scope:** First review covers Home, Chat, Workbench, and the primary navigation behavior.

These are structural wireframes, not final visual designs or implemented screens. Controls shown here describe intended behavior and must be connected to real functionality during implementation.

## 1. Global application shell

### Desktop layout

```text
┌────────────────────────────────────────────────────────────────────────────┐
│ NOVA mark   NOVA AI       Search anything...             Notifications  User│
├───────────────┬────────────────────────────────────────────┬───────────────┤
│ HOME          │                                            │ CONTEXT       │
│ Chat          │             ACTIVE WORK AREA               │ PANEL         │
│ Workbench     │                                            │ (collapsible) │
│ Documents     │                                            │               │
│ Coding        │                                            │ Recent files  │
│ Vision        │                                            │ Task details  │
│ Voice         │                                            │ Sources       │
│ Research      │                                            │               │
│               │                                            │               │
│ Settings      │                                            │               │
└───────────────┴────────────────────────────────────────────┴───────────────┘
```

- Left navigation remains consistent across the authenticated app and can collapse.
- The center is the primary task area.
- The right context panel is optional and changes based on the active capability.
- On narrow screens, navigation becomes a compact mobile switcher and the context panel becomes a drawer.

## 2. Home dashboard

### Purpose
Give the user a clear starting point and direct access to common tasks without making the page feel crowded.

### Structure

```text
┌───────────────────────────────────────────────────────────────┐
│ Good day. What would you like to work on?                     │
│ [ Ask NOVA, create something, or upload a file...          ➤ ]│
│                                                               │
│ QUICK ACTIONS                                                 │
│ [Chat] [Documents] [Coding] [Vision] [Voice] [Research]       │
│                                                               │
│ CONTINUE WORKING                                              │
│ [Recent task card] [Recent task card] [Recent task card]      │
│                                                               │
│ RECENT FILES                         YOUR WORKSPACE            │
│ [File row]                           [Memory & privacy]        │
│ [File row]                           [Settings]                │
└───────────────────────────────────────────────────────────────┘
```

### Required behavior
- Intent field accepts a prompt and routes it to the appropriate capability.
- Quick actions open the corresponding workspace.
- Recent task cards reopen the correct conversation or task.
- Recent files open the document/image viewer appropriate to their type.
- Empty state explains how to start when the user has no history.
- Loading and failure states are visible; no fake activity or placeholder results.

## 3. Chat workspace

### Purpose
Provide a focused conversation experience with clear access to attachments and tools.

### Structure

```text
┌───────────────────────────────────────────────────────────────┐
│ Chat     Conversation title                    [New] [More]   │
├───────────────────────────────────────────────┤───────────────┤
│                                               │ CONTEXT       │
│                  NOVA response                │ Files         │
│                                               │ Sources       │
│       User message                            │ Task status   │
│                                               │               │
│                  NOVA response                │               │
│                                               │               │
│                                               │               │
│ [Attach] [Image] [Voice] [Tools]               │               │
│ [Message NOVA................................ ➤]│               │
└───────────────────────────────────────────────┴───────────────┘
```

### Required behavior
- Conversation history is readable and preserves message order.
- Composer supports text and only those attachment/tool types that are actually integrated.
- Show clear sending, generating, stopped, retry, and error states.
- Provide copy and feedback actions where supported.
- The user can start a new conversation without accidentally losing an unsaved draft.
- Context panel shows relevant files/sources only when available.

## 4. NOVA Workbench

### Purpose
A task-oriented area for working with documents, code, research, and media in a unified layout.

### Structure

```text
┌────────────────────────────────────────────────────────────────┐
│ Workbench     Current task                         [Save] [More]│
├────────────────────────────────────────────────────────────────┤
│ [All tools] [Documents] [Code] [Research] [Vision] [Voice]      │
├──────────────────────────────────────┬─────────────────────────┤
│                                      │ TASK / CONTEXT           │
│         ACTIVE TOOL CANVAS           │ Selected files           │
│                                      │ Sources                  │
│   Upload, editor, preview, or         │ Activity                 │
│   research results depending on      │ Output / status          │
│   the selected tool                  │                          │
│                                      │                          │
├──────────────────────────────────────┴─────────────────────────┤
│ Ask NOVA about this task...                              [Send]  │
└────────────────────────────────────────────────────────────────┘
```

### Required behavior
- Tool tabs switch the active task view without silently discarding work.
- Documents view supports upload, preview, summary, and questions only after backend support exists.
- Code view supports editor/output/review states only after a real execution or analysis provider is integrated.
- Research view distinguishes sourced findings from unsourced assistant text.
- Save state is explicit: saved, saving, or unsaved.
- Destructive actions require confirmation.

## 5. Mobile navigation and layout

- Primary destinations: Home, Chat, Workbench, Files, Profile.
- Capability selection appears inside Workbench rather than forcing every tool into the bottom bar.
- One main column at a time; secondary context opens as a drawer.
- Composer remains accessible and does not cover the active content.
- Touch targets, keyboard behavior, and safe-area spacing must be tested on real devices.

## 6. Primary user journeys

### Journey A — Start a chat
Home → Chat quick action or intent field → enter message → receive response → continue or save conversation.

### Journey B — Analyze a document
Home → Documents → upload file → confirm file is accepted → inspect preview → ask a question or request summary → review answer and source references → save task.

### Journey C — Work with code
Home → Coding → provide code/task → choose explain, review, or debug → inspect result → run tests only when a real execution environment is available → review test outcome.

### Journey D — Research a topic
Home → Research → enter question → inspect sources → review synthesized answer with citations → open source → save research task.

## 7. Accessibility and responsive acceptance checklist

- [ ] Main navigation is keyboard accessible and has clear active states.
- [ ] Text and controls meet contrast requirements.
- [ ] Focus indicators are visible.
- [ ] Screen-reader names exist for icon-only controls.
- [ ] Layout works at mobile, tablet, and desktop widths.
- [ ] Reduced-motion preference is respected.
- [ ] Empty, loading, success, and error states are specified.
- [ ] Switching tasks does not silently discard drafts.
- [ ] No nonfunctional control is presented as active.

## 8. Review gate

The owner should review:
1. Whether the desktop navigation and three-column shell are understandable.
2. Whether Home has the right amount of information.
3. Whether Chat and Workbench are clearly different.
4. Whether the mobile destinations are sufficient.

**Next step after approval:** define design tokens and reusable components, then produce high-fidelity responsive screens. Do not begin frontend coding before this review gate is approved.
