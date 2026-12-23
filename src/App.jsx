import { useState } from 'react'
import './App.css'
import Container from '@mui/material/Container';
import Typography from '@mui/material/Typography';
import { Alert, Button, Chip, Stack, TextField } from '@mui/material';
import Box from '@mui/material/Box';
import FormControl from '@mui/material/FormControl';
import InputLabel from '@mui/material/InputLabel';
import Select from '@mui/material/Select';
import MenuItem from '@mui/material/MenuItem';
import CircularProgress from '@mui/material/CircularProgress';
import axios from 'axios';

const apiBaseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8082';

const TONE_OPTIONS = [
  { value: 'PROFESSIONAL', label: 'Professional' },
  { value: 'CASUAL', label: 'Casual' },
  { value: 'FRIENDLY', label: 'Friendly' },
  { value: 'CONCISE', label: 'Concise' },
  { value: 'FORMAL', label: 'Formal' },
];

function formatProblemDetail(error) {
  if (!error.response) {
    return 'Could not reach the email service. Check that the backend is running and try again.';
  }

  const data = error.response.data;
  if (!data || typeof data !== 'object') {
    return 'An error occurred while generating the reply. Please try again.';
  }

  const parts = [];
  if (data.detail) {
    parts.push(data.detail);
  } else if (data.title) {
    parts.push(data.title);
  }

  if (Array.isArray(data.errors) && data.errors.length > 0) {
    parts.push(data.errors.join(' '));
  }

  return parts.length > 0
    ? parts.join(' ')
    : 'An error occurred while generating the reply. Please try again.';
}

function App() {
  const [emailContent, setEmailContent] = useState('');
  const [tone, setTone] = useState('PROFESSIONAL');
  const [additionalInstructions, setAdditionalInstructions] = useState('');
  const [draft, setDraft] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [copiedField, setCopiedField] = useState('');

  const handleSubmit = async () => {
    const trimmedContent = emailContent.trim();
    if (!trimmedContent) {
      setDraft(null);
      setCopiedField('');
      setError('Please paste the original email before generating a reply.');
      return;
    }

    setLoading(true);
    setError('');
    setDraft(null);
    setCopiedField('');

    const payload = {
      emailContent: trimmedContent,
      tone,
    };
    const trimmedInstructions = additionalInstructions.trim();
    if (trimmedInstructions) {
      payload.additionalInstructions = trimmedInstructions;
    }

    try {
      const response = await axios.post(`${apiBaseUrl}/api/email/generate`, payload);
      setDraft(response.data);
    } catch (requestError) {
      setError(formatProblemDetail(requestError));
      console.error('Error generating reply:', requestError);
    } finally {
      setLoading(false);
    }
  };

  const copyText = async (field, text) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedField(field);
      window.setTimeout(() => {
        setCopiedField((current) => (current === field ? '' : current));
      }, 1500);
    } catch (copyError) {
      setError('Could not copy to the clipboard. Please copy the text manually.');
      console.error('Error copying text:', copyError);
    }
  };

  const followUpSuggestions = Array.isArray(draft?.followUpSuggestions)
    ? draft.followUpSuggestions.filter(Boolean)
    : [];

  return (
    <Container maxWidth="md" sx={{ py: 4 }}>
      <Typography variant="h4" component="h1" gutterBottom>
        Email Reply Generator
      </Typography>
      <Box sx={{ mx: 3 }}>
        <TextField
          fullWidth
          multiline
          rows={6}
          label="Original Email Content"
          value={emailContent || ''}
          onChange={(e) => setEmailContent(e.target.value)}
          inputProps={{ maxLength: 8000 }}
          helperText={`${emailContent.length}/8000`}
          sx={{ mb: 2 }} />

        <FormControl fullWidth sx={{ mb: 2 }}>
          <InputLabel>Tone</InputLabel>
          <Select
            value={tone}
            label="Tone"
            onChange={(e) => setTone(e.target.value)}>
            {TONE_OPTIONS.map((option) => (
              <MenuItem key={option.value} value={option.value}>{option.label}</MenuItem>
            ))}
          </Select>
        </FormControl>

        <TextField
          fullWidth
          label="Additional Instructions (Optional)"
          placeholder="e.g., Politely decline and suggest Friday at 3 PM"
          value={additionalInstructions}
          onChange={(e) => setAdditionalInstructions(e.target.value)}
          inputProps={{ maxLength: 500 }}
          helperText={`${additionalInstructions.length}/500`}
          sx={{ mb: 2 }} />

        <Button
          variant="contained"
          onClick={handleSubmit}
          disabled={loading || !emailContent.trim()}
          fullWidth>
          {loading ? <CircularProgress size={24} /> : 'Generate Reply'}
        </Button>
      </Box>

      {error && (
        <Alert severity="error" sx={{ mt: 2 }}>
          {error}
        </Alert>
      )}

      {draft && (
        <Box sx={{ mt: 3 }}>
          <Typography variant="h6" gutterBottom>
            Generated Reply:
          </Typography>

          <TextField
            fullWidth
            label="Subject"
            value={draft.subject || ''}
            InputProps={{ readOnly: true }}
            sx={{ mb: 1 }} />
          <Button
            variant="outlined"
            onClick={() => copyText('subject', draft.subject || '')}>
            {copiedField === 'subject' ? 'Copied!' : 'Copy Subject'}
          </Button>

          <TextField
            fullWidth
            multiline
            rows={6}
            label="Body"
            value={draft.body || ''}
            InputProps={{ readOnly: true }}
            sx={{ mt: 2, mb: 1 }} />
          <Stack direction="row" spacing={1} sx={{ mb: 2 }}>
            <Button
              variant="outlined"
              onClick={() => copyText('body', draft.body || '')}>
              {copiedField === 'body' ? 'Copied!' : 'Copy Body'}
            </Button>
            <Button
              variant="outlined"
              onClick={() => copyText('full', `Subject: ${draft.subject || ''}\n\n${draft.body || ''}`)}>
              {copiedField === 'full' ? 'Copied!' : 'Copy Full Email'}
            </Button>
          </Stack>

          {followUpSuggestions.length > 0 && (
            <Box>
              <Typography variant="subtitle1" gutterBottom>
                Follow-up Suggestions
              </Typography>
              <Stack direction="row" spacing={1} useFlexGap flexWrap="wrap">
                {followUpSuggestions.map((suggestion) => (
                  <Chip key={suggestion} label={suggestion} />
                ))}
              </Stack>
            </Box>
          )}
        </Box>
      )}
    </Container>
  )
}

export default App;
