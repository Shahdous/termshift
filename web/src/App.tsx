import { useQuery } from '@tanstack/react-query'
import { fetchHello } from './api'

export default function App() {
  // Render's free tier sleeps after 15 minutes idle, so the first request
  // can take about a minute. Retry a few times before showing an error.
  const { data, error, isPending } = useQuery({
    queryKey: ['hello'],
    queryFn: fetchHello,
    retry: 4,
    retryDelay: (attempt) => Math.min(2000 * 2 ** attempt, 20000),
  })

  return (
    <main className="mx-auto flex min-h-screen max-w-xl flex-col justify-center gap-4 px-4">
      <h1 className="text-4xl font-bold">TermShift</h1>
      <p className="text-slate-600">Shift scheduling built around class timetables and exam weeks.</p>

      <section className="rounded-lg border border-slate-200 p-4" aria-live="polite">
        {isPending && <p>Waking up the API. The first load can take up to a minute.</p>}
        {error && <p className="text-red-600">Could not reach the API: {error.message}</p>}
        {data && (
          <>
            <p className="font-medium">{data.message}</p>
            <p className="text-sm text-slate-500">Database time: {data.databaseTime}</p>
          </>
        )}
      </section>
    </main>
  )
}
