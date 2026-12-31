import { useCallback, useEffect, useState } from 'react';
import { knowledgeApi } from '../../api/knowledgeApi.js';
import { useAuth } from '../../hooks/useAuth.js';
import { extractErrorMessage } from '../../utils/errorUtils.js';
import StatusBadge from '../../components/StatusBadge.jsx';

export default function KnowledgeView() {
  const { isAdmin } = useAuth();
  const [docs, setDocs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [file, setFile] = useState(null);
  const [category, setCategory] = useState('POLICY');
  const [accessScope, setAccessScope] = useState('PUBLIC');
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');

  const loadDocs = useCallback(async () => {
    setLoading(true);
    try {
      setDocs(await knowledgeApi.list());
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDocs();
  }, [loadDocs]);

  const handleUpload = async (e) => {
    e.preventDefault();
    if (!file) return;
    setUploading(true);
    setError('');
    setInfo('');
    try {
      const created = await knowledgeApi.upload(file, category, accessScope);
      setDocs((prev) => [created, ...prev]);
      setFile(null);
      setInfo(`Uploaded "${created.filename}" — status: ${created.status} (${created.chunkCount} chunks).`);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setUploading(false);
    }
  };

  const handleReprocess = async (id) => {
    setError('');
    setInfo('');
    try {
      const updated = await knowledgeApi.reprocess(id);
      setDocs((prev) => prev.map((d) => (d.id === id ? updated : d)));
      setInfo(`Reprocessed "${updated.filename}" — status: ${updated.status} (${updated.chunkCount} chunks).`);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleDelete = async (id) => {
    setError('');
    setInfo('');
    try {
      await knowledgeApi.remove(id);
      setDocs((prev) => prev.filter((d) => d.id !== id));
      setInfo('Document and associated vectors deleted.');
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div>
      {isAdmin && (
        <div className="card">
          <h2 className="card-title mb-2">Upload Knowledge Document (PDF / TXT, max 10 MB)</h2>
          {error && <div className="alert alert-error">{error}</div>}
          {info && <div className="alert alert-success">{info}</div>}
          <form onSubmit={handleUpload}>
            <div className="form-row">
              <div className="form-group">
                <label className="form-label" htmlFor="kb-file">Document File</label>
                <input
                  id="kb-file"
                  type="file"
                  className="input"
                  accept=".pdf,.txt,application/pdf,text/plain"
                  onChange={(e) => setFile(e.target.files?.[0] || null)}
                  required
                />
              </div>
              <div className="form-group">
                <label className="form-label" htmlFor="kb-category">Category</label>
                <input
                  id="kb-category"
                  className="input"
                  value={category}
                  onChange={(e) => setCategory(e.target.value)}
                  placeholder="REFUND, DELIVERY, FAQ..."
                />
              </div>
              <div className="form-group">
                <label className="form-label" htmlFor="kb-scope">Access Scope</label>
                <select id="kb-scope" className="select" value={accessScope} onChange={(e) => setAccessScope(e.target.value)}>
                  <option value="PUBLIC">PUBLIC (Customers & Staff)</option>
                  <option value="INTERNAL">INTERNAL (Agents & Admins only)</option>
                </select>
              </div>
            </div>
            <button type="submit" className="btn btn-primary" disabled={uploading || !file}>
              {uploading ? 'Extracting & Embedding...' : 'Upload & Ingest'}
            </button>
          </form>
        </div>
      )}

      {!isAdmin && error && <div className="alert alert-error">{error}</div>}

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Indexed Documents ({docs.length})</h2>
          <button type="button" className="btn btn-secondary btn-sm" onClick={loadDocs}>Refresh</button>
        </div>
        {loading ? (
          <p className="muted">Loading documents...</p>
        ) : docs.length === 0 ? (
          <p className="muted">No documents uploaded yet. Upload sample files from <code>sample-docs/</code> to ground the AI assistant.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Filename</th>
                  <th>Type</th>
                  <th>Category</th>
                  <th>Scope</th>
                  <th>Status</th>
                  <th>Chunks</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {docs.map((d) => (
                  <tr key={d.id}>
                    <td>
                      <strong>{d.filename}</strong>
                      {d.errorMessage && <div className="muted" style={{ color: 'var(--danger)' }}>{d.errorMessage}</div>}
                    </td>
                    <td>{d.fileType}</td>
                    <td>{d.category}</td>
                    <td><StatusBadge value={d.accessScope} /></td>
                    <td><StatusBadge value={d.status} /></td>
                    <td>{d.chunkCount}</td>
                    <td>
                      {isAdmin && (
                        <div className="flex-gap">
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => handleReprocess(d.id)}>
                            Reprocess
                          </button>
                          <button type="button" className="btn btn-danger btn-sm" onClick={() => handleDelete(d.id)}>
                            Delete
                          </button>
                        </div>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
