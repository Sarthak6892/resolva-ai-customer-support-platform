export function extractErrorMessage(err, fallback = 'Something went wrong. Please try again.') {
  if (!err) return fallback;
  if (err.response?.data?.message) {
    return err.response.data.message;
  }
  if (typeof err.response?.data === 'string' && err.response.data.length < 200) {
    return err.response.data;
  }
  if (err.message) {
    return err.message;
  }
  return fallback;
}
