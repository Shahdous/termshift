// Base URL of the Spring Boot API. Set VITE_API_URL at build time
// (on Vercel, in Project Settings > Environment Variables).
// Falls back to the local backend for `npm run dev`.
export const API_URL = (import.meta.env.VITE_API_URL ?? 'http://localhost:8080').replace(/\/$/, '')

export type Hello = {
  message: string
  databaseTime: string
}

export async function fetchHello(): Promise<Hello> {
  const res = await fetch(`${API_URL}/api/hello`)
  if (!res.ok) {
    throw new Error(`API returned ${res.status}`)
  }
  return res.json()
}
