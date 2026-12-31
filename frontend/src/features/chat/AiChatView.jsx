import { useCallback, useEffect, useState } from 'react';
import { aiApi } from '../../api/aiApi.js';
import { extractErrorMessage } from '../../utils/errorUtils.js';

export default function AiChatView() {
  const [conversations, setConversations] = useState([]);
  const [activeId, setActiveId] = useState(null);
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');

  const loadConversations = useCallback(async () => {
    try {
      setConversations(await aiApi.listConversations());
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  }, []);

  useEffect(() => {
    loadConversations();
  }, [loadConversations]);

  const selectConversation = async (id) => {
    setError('');
    setActiveId(id);
    try {
      const detail = await aiApi.getConversation(id);
      setMessages(detail.messages || []);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleNewChat = () => {
    setActiveId(null);
    setMessages([]);
    setError('');
  };

  const handleDeleteConversation = async (e, id) => {
    e.stopPropagation();
    try {
      await aiApi.deleteConversation(id);
      setConversations((prev) => prev.filter((c) => c.id !== id));
      if (activeId === id) {
        handleNewChat();
      }
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleSend = async (e) => {
    e.preventDefault();
    const text = input.trim();
    if (!text || sending) return;

    setInput('');
    setError('');
    setSending(true);
    setMessages((prev) => [...prev, { id: `tmp-${Date.now()}`, role: 'USER', content: text }]);

    try {
      const data = await aiApi.chat(activeId, text);
      if (!activeId) {
        setActiveId(data.conversationId);
        loadConversations();
      }
      setMessages((prev) => [
        ...prev,
        {
          id: `asst-${Date.now()}`,
          role: 'ASSISTANT',
          content: data.answer,
          sources: data.sources || [],
        },
      ]);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to reach AI Assistant'));
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="chat-layout">
      <div className="card">
        <button type="button" className="btn btn-primary btn-block" onClick={handleNewChat}>
          + New Conversation
        </button>
        <div className="conversation-list">
          {conversations.length === 0 && (
            <p className="muted mt-2">No conversations yet. Ask about refund policies or order ORD-1001.</p>
          )}
          {conversations.map((c) => (
            <div
              key={c.id}
              className={`conversation-item ${activeId === c.id ? 'active' : ''}`}
              onClick={() => selectConversation(c.id)}
            >
              <span className="conversation-title">{c.title}</span>
              <button
                type="button"
                className="btn btn-danger btn-sm"
                onClick={(e) => handleDeleteConversation(e, c.id)}
                title="Delete conversation"
              >
                ×
              </button>
            </div>
          ))}
        </div>
      </div>

      <div className="card chat-panel">
        <div className="card-header">
          <div>
            <h2 className="card-title">Resolva AI Assistant</h2>
            <div className="muted">Grounded RAG answers from uploaded policies + live order/ticket lookup tools</div>
          </div>
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        <div className="chat-messages">
          {messages.length === 0 && (
            <div className="muted">
              Try asking:
              <ul>
                <li>"What is your refund policy?"</li>
                <li>"Where is my order ORD-1001?"</li>
                <li>"Show me my recent support tickets."</li>
              </ul>
            </div>
          )}
          {messages.map((m) => (
            <div key={m.id} className={`chat-bubble ${m.role === 'USER' ? 'user' : 'assistant'}`}>
              <div>{m.content}</div>
              {m.sources?.length > 0 && (
                <div className="source-chips">
                  {m.sources.map((s) => (
                    <span key={s.documentId} className="source-chip">Source: {s.filename}</span>
                  ))}
                </div>
              )}
            </div>
          ))}
          {sending && <div className="chat-bubble assistant muted">Thinking...</div>}
        </div>

        <form className="chat-composer" onSubmit={handleSend}>
          <input
            className="input"
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Ask a policy question or check order ORD-1001..."
            disabled={sending}
          />
          <button type="submit" className="btn btn-primary" disabled={sending || !input.trim()}>
            Send
          </button>
        </form>
      </div>
    </div>
  );
}
