import { getChatSessions, NotImplementedApiError } from '@/api'

describe('api pending placeholders', () => {
  it('throws NotImplementedApiError for interfaces not wired to backend yet', async () => {
    await expect(getChatSessions()).rejects.toBeInstanceOf(NotImplementedApiError)
  })
})
