# Conversation model

Conversations and messages are account scoped. `ConversationContextBuilder` builds a bounded window after the last context clear. Previous answers are context only, never evidence. `FollowUpResolver` resolves document and asset references and asks for clarification when context is missing. Duplicate client message ids replay the completed answer.
