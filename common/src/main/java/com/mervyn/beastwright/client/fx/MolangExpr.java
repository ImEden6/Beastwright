package com.mervyn.beastwright.client.fx;

import java.util.ArrayList;
import java.util.List;

public final class MolangExpr {

    public interface Context {
        float random(float min, float max);

        float age();

        float lifetime();

        float random3();
    }

    private sealed interface Node permits Lit, Var, Neg, Bin, Call {
        float eval(Context ctx);
    }

    private record Lit(float value) implements Node {
        @Override
        public float eval(Context ctx) {
            return value;
        }
    }

    private record Var(int id) implements Node {
        @Override
        public float eval(Context ctx) {
            return switch (id) {
                case 0 -> ctx.age();
                case 1 -> ctx.lifetime();
                case 2 -> ctx.random3();
                default -> 0.0f;
            };
        }
    }

    private record Neg(Node inner) implements Node {
        @Override
        public float eval(Context ctx) {
            return -inner.eval(ctx);
        }
    }

    private record Bin(char op, Node left, Node right) implements Node {
        @Override
        public float eval(Context ctx) {
            float a = left.eval(ctx);
            float b = right.eval(ctx);
            return switch (op) {
                case '+' -> a + b;
                case '-' -> a - b;
                case '*' -> a * b;
                case '/' -> b == 0.0f ? 0.0f : a / b;
                default -> 0.0f;
            };
        }
    }

    private record Call(int fn, List<Node> args) implements Node {
        @Override
        public float eval(Context ctx) {
            return switch (fn) {
                case 0 -> {
                    float min = args.get(0).eval(ctx);
                    float max = args.get(1).eval(ctx);
                    yield ctx.random(min, max);
                }
                case 1 -> {
                    float a = args.get(0).eval(ctx);
                    float b = args.get(1).eval(ctx);
                    float t = args.get(2).eval(ctx);
                    yield a + (b - a) * t;
                }
                default -> 0.0f;
            };
        }
    }

    private final Node root;

    private MolangExpr(Node root) {
        this.root = root;
    }

    public static MolangExpr constant(float value) {
        return new MolangExpr(new Lit(value));
    }

    public static MolangExpr parse(String raw) {
        return new MolangExpr(new Parser(raw).parseExpr());
    }

    public float eval(Context ctx) {
        return root.eval(ctx);
    }

    private static final class Parser {
        private final String s;
        private int pos;

        Parser(String s) {
            this.s = s;
        }

        Node parseExpr() {
            Node left = parseTerm();
            while (skipWs() < s.length()) {
                char c = s.charAt(pos);
                if (c == '+' || c == '-') {
                    pos++;
                    left = new Bin(c, left, parseTerm());
                } else {
                    break;
                }
            }
            return left;
        }

        private Node parseTerm() {
            Node left = parseUnary();
            while (skipWs() < s.length()) {
                char c = s.charAt(pos);
                if (c == '*' || c == '/') {
                    pos++;
                    left = new Bin(c, left, parseUnary());
                } else {
                    break;
                }
            }
            return left;
        }

        private Node parseUnary() {
            skipWs();
            if (pos < s.length() && s.charAt(pos) == '-') {
                pos++;
                return new Neg(parseUnary());
            }
            if (pos < s.length() && s.charAt(pos) == '+') {
                pos++;
                return parseUnary();
            }
            return parsePrimary();
        }

        private Node parsePrimary() {
            skipWs();
            if (pos >= s.length()) {
                throw new IllegalArgumentException("Unexpected end of Molang expression: " + s);
            }
            char c = s.charAt(pos);
            if (c == '(') {
                pos++;
                Node inner = parseExpr();
                skipWs();
                if (pos >= s.length() || s.charAt(pos) != ')') {
                    throw new IllegalArgumentException("Missing ')' in Molang expression: " + s);
                }
                pos++;
                return inner;
            }
            if (Character.isDigit(c) || c == '.') {
                int start = pos;
                while (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) {
                    pos++;
                }
                return new Lit(Float.parseFloat(s.substring(start, pos)));
            }
            int start = pos;
            while (pos < s.length() && (Character.isLetterOrDigit(s.charAt(pos)) || s.charAt(pos) == '_' || s.charAt(pos) == '.')) {
                pos++;
            }
            String ident = s.substring(start, pos);
            skipWs();
            if (pos < s.length() && s.charAt(pos) == '(') {
                pos++;
                List<Node> args = new ArrayList<>();
                skipWs();
                if (pos < s.length() && s.charAt(pos) != ')') {
                    args.add(parseExpr());
                    while (skipWs() < s.length() && s.charAt(pos) == ',') {
                        pos++;
                        args.add(parseExpr());
                    }
                }
                if (pos >= s.length() || s.charAt(pos) != ')') {
                    throw new IllegalArgumentException("Missing ')' after call " + ident + " in: " + s);
                }
                pos++;
                return switch (ident) {
                    case "math.random" -> new Call(0, args);
                    case "math.lerp" -> new Call(1, args);
                    default -> throw new IllegalArgumentException("Unknown Molang function: " + ident);
                };
            }
            return switch (ident) {
                case "variable.particle_age", "v.particle_age" -> new Var(0);
                case "variable.particle_lifetime", "v.particle_lifetime" -> new Var(1);
                case "variable.particle_random_3", "v.particle_random_3" -> new Var(2);
                default -> throw new IllegalArgumentException("Unknown Molang variable: " + ident);
            };
        }

        private int skipWs() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) {
                pos++;
            }
            return pos;
        }
    }
}
