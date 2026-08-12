const KEY = 'kenjo.clubId'

/**
 * API везде скоупится клубом. Полноценного переключателя пока нет —
 * держим выбранный клуб рядом с сессией пользователя.
 */
export function getClubId(): number {
  const stored = localStorage.getItem(KEY)
  if (stored) {
    const parsed = Number(stored)
    if (Number.isFinite(parsed) && parsed > 0) return parsed
  }
  return Number(import.meta.env.VITE_CLUB_ID ?? '1')
}

export function setClubId(clubId: number): void {
  localStorage.setItem(KEY, String(clubId))
}
