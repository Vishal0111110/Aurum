import { Routes, Route, Navigate } from 'react-router-dom';
import Layout from './components/layout/Layout';
import PortfolioDashboard from './pages/PortfolioDashboard';
import Onboarding from './pages/Onboarding';
import TitlePage from './pages/TitlePage';
import PortfolioOverview from './pages/PortfolioOverview';
import Explore from './pages/Explore';
import StockDetail from './pages/StockDetail';
import RiskDecomposition from './pages/RiskDecomposition';
import ResearchLabPro from './pages/ResearchLabPro';
import DecisionJournal from './pages/DecisionJournal';
import AgentAdvisory from './pages/AgentAdvisory';
import BehavioralAnalytics from './pages/BehavioralAnalytics';
import MarketNews from './pages/MarketNews';
import Configuration from './pages/Configuration';

function App() {
  return (
    <Routes>
      <Route path="/" element={<TitlePage />} />
      <Route path="/onboarding" element={<Onboarding />} />
      <Route path="/overview" element={<Layout><PortfolioOverview /></Layout>} />
      <Route path="/portfolio" element={<Layout><PortfolioDashboard /></Layout>} />
      <Route path="/explore" element={<Layout><Explore /></Layout>} />
      <Route path="/stock/:symbol" element={<Layout><StockDetail /></Layout>} />
      <Route path="/risk" element={<Layout><RiskDecomposition /></Layout>} />
      <Route path="/research" element={<Layout><ResearchLabPro /></Layout>} />
      <Route path="/journal" element={<Layout><DecisionJournal /></Layout>} />
      <Route path="/agents" element={<Layout><AgentAdvisory /></Layout>} />
      <Route path="/agent-advisory" element={<Layout><AgentAdvisory /></Layout>} />
      <Route path="/behavior" element={<Layout><BehavioralAnalytics /></Layout>} />
      <Route path="/news" element={<Layout><MarketNews /></Layout>} />
      <Route path="/config" element={<Layout><Configuration /></Layout>} />
      {/* Redirect any unknown route to TitlePage */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

export default App;
