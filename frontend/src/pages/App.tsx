import React from "react";
import { Link, Route, Routes, useLocation } from "react-router-dom";
import AssessmentIcon from "@mui/icons-material/Assessment";
import ShieldIcon from "@mui/icons-material/Shield";
import VisibilityIcon from "@mui/icons-material/Visibility";
import AccountBalanceWalletIcon from "@mui/icons-material/AccountBalanceWallet";
import HowToRegIcon from "@mui/icons-material/HowToReg";
import { AdminDashboard } from "./AdminDashboard";
import { BeneficiaryApplicationPortal } from "./BeneficiaryApplicationPortal";
import { FraudMonitoringPanel } from "./FraudMonitoringPanel";
import { BlockchainTransactionTracker } from "./BlockchainTransactionTracker";
import { PublicTransparencyDashboard } from "./PublicTransparencyDashboard";

const Shell: React.FC = () => {
  const location = useLocation();
  const path = location.pathname;

  const isActive = (href: string) => (path === href ? "sidebar-link active" : "sidebar-link");

  return (
    <div className="app">
      <aside className="sidebar">
        <div className="sidebar-header">
          <div className="brand">GovGuard</div>
        </div>
        <nav className="sidebar-nav">
          <Link to="/" className={isActive("/")}>
            <span style={{ display: "inline-flex", gap: 10, alignItems: "center" }}>
              <HowToRegIcon fontSize="small" /> Beneficiary Portal
            </span>
          </Link>
          <Link to="/admin" className={isActive("/admin")}>
            <span style={{ display: "inline-flex", gap: 10, alignItems: "center" }}>
              <AssessmentIcon fontSize="small" /> Admin Dashboard
            </span>
          </Link>
          <Link to="/fraud" className={isActive("/fraud")}>
            <span style={{ display: "inline-flex", gap: 10, alignItems: "center" }}>
              <ShieldIcon fontSize="small" /> Fraud Monitoring
            </span>
          </Link>
          <Link to="/blockchain" className={isActive("/blockchain")}>
            <span style={{ display: "inline-flex", gap: 10, alignItems: "center" }}>
              <AccountBalanceWalletIcon fontSize="small" /> Blockchain Tracker
            </span>
          </Link>
          <Link to="/transparency" className={isActive("/transparency")}>
            <span style={{ display: "inline-flex", gap: 10, alignItems: "center" }}>
              <VisibilityIcon fontSize="small" /> Public Transparency
            </span>
          </Link>
        </nav>
      </aside>
      <div className="layout-main">
        <header className="topbar">
          <div className="topbar-user">GovGuard · AI Welfare Governance Platform</div>
        </header>
        <main>
          <Routes>
            <Route path="/" element={<BeneficiaryApplicationPortal />} />
            <Route path="/admin" element={<AdminDashboard />} />
            <Route path="/fraud" element={<FraudMonitoringPanel />} />
            <Route path="/blockchain" element={<BlockchainTransactionTracker />} />
            <Route path="/transparency" element={<PublicTransparencyDashboard />} />
          </Routes>
        </main>
      </div>
    </div>
  );
};

export const App: React.FC = () => {
  return <Shell />;
};

