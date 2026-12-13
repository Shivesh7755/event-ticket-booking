/** Shared look of the login and register pages: a colourful panel on the left, the form on the right. */
export default function AuthLayout({ title, subtitle, children }) {
  return (
    <div className="mx-auto grid min-h-[calc(100vh-4rem)] max-w-5xl items-center gap-8 px-4 py-10 md:grid-cols-2">
      <div className="hidden rounded-3xl bg-gradient-to-br from-indigo-600 via-violet-600 to-fuchsia-600 p-10 text-white shadow-card md:block">
        <p className="mb-3 text-sm font-semibold uppercase tracking-widest text-indigo-100">Eventually</p>
        <h2 className="mb-4 text-4xl font-extrabold leading-tight">Find it.<br />Book it.<br />Be there.</h2>
        <p className="text-indigo-100">
          Concerts, conferences, sports and theatre - pick your seats in a few clicks and manage every booking in one place.
        </p>
      </div>
      <div className="rounded-3xl bg-white p-8 shadow-card ring-1 ring-slate-200/70">
        <h1 className="mb-1 text-2xl font-extrabold text-slate-900">{title}</h1>
        <p className="mb-6 text-sm text-slate-600">{subtitle}</p>
        {children}
      </div>
    </div>
  )
}
