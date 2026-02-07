export default function ResearchLab() {
  return (
    <div className="h-full flex flex-col gap-5 p-5 overflow-auto">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-gray-900 dark:text-white">Research Lab</h1>
        <p className="text-sm text-gray-500 dark:text-gray-400 mt-1">
          Create and validate hypotheses, run backtests, and manage paper trading
        </p>
      </div>

      <div className="flex gap-5">
        <div className="w-80 card">
          <h3 className="text-lg font-semibold mb-4">Hypothesis Library</h3>
          <div className="h-96 flex items-center justify-center text-gray-500">
            Hypothesis list coming soon
          </div>
        </div>

        <div className="flex-1 card">
          <h3 className="text-lg font-semibold mb-4">Workspace</h3>
          <div className="h-96 flex items-center justify-center text-gray-500">
            Research workspace coming soon
          </div>
        </div>

        <div className="w-80 card">
          <h3 className="text-lg font-semibold mb-4">Intelligence Feed</h3>
          <div className="h-96 flex items-center justify-center text-gray-500">
            Related news & reports coming soon
          </div>
        </div>
      </div>
    </div>
  );
}
