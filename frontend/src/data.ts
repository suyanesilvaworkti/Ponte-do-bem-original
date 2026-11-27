import { ClipboardList, HandHeart, HeartHandshake, LayoutDashboard, Package, Tags, Users } from "lucide-react";
import type { NavigationItem } from "./types";

export const navigation: NavigationItem[] = [
  { label: "Visão geral", icon: LayoutDashboard, available: true },
  { label: "Beneficiários", icon: Users, available: true },
  { label: "Tipos de beneficiário", icon: Tags, available: true },
  { label: "Doadores", icon: HeartHandshake, available: true },
  { label: "Itens", icon: Package, available: true },
  { label: "Solicitações", icon: ClipboardList, available: true },
  { label: "Doações efetivadas", icon: HandHeart, available: true },
];
