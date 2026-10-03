package org.example;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import org.example.entity.Cell;
import org.example.entity.Edge;
import org.example.entity.Line;
import org.example.entity.Point;
import org.example.utils.EdgeUtils;
import org.example.utils.VectorUtils;

import java.util.*;

import static java.lang.Math.*;
import static org.example.utils.EdgeUtils.*;
import static org.example.utils.LineUtils.*;
import static org.example.utils.VectorUtils.*;

@Slf4j
public class Main extends Application {
    private final Pane pane = new Pane();
    private final BorderPane borderPane = new BorderPane();
    private final Map<Cell, Edge> idleEdges = new HashMap<>();

    public void start(Stage stage) {
        final Set<Point> points = new HashSet<>();

        borderPane.setCenter(pane);

        Button button = new Button("Voronoy diagram");
        button.setLayoutX(10); // X координата
        button.setLayoutY(950);
        borderPane.setBottom(button);
        pane.getChildren().add(button);

//        points.add(new Point(436, 338));
//        points.add(new Point(438, 397));
//        points.add(new Point(438, 433));
//        points.add(new Point(440, 188));
//        points.add(new Point(440, 483));
//        points.add(new Point(441, 255));
//
//
//        points.add(new Point(441, 428));
//        points.add(new Point(442, 85));
//        points.add(new Point(443, 264));
//        points.add(new Point(443, 273));
//        points.add(new Point(444, 394));
//        points.add(new Point(445, 451));
//        points.add(new Point(445, 476));


        points.forEach(p -> {
            Circle circle = new Circle(p.getX(), p.getY(), 1.5, Color.RED);
            Label label = new Label(+circle.getCenterX() + ", " + circle.getCenterY());
            label.relocate(circle.getCenterX(), circle.getCenterY());
            pane.getChildren().addAll(circle);
        });


        int width = 1500;
        int height = 1000;
        Scene scene = new Scene(borderPane, width, height);
        scene.setOnMouseClicked((MouseEvent event) -> {
            double x = event.getX();
            double y = event.getY();

            // Додаємо точку на екран
            Circle circle = new Circle(x, y, 1.5, Color.RED);
            borderPane.getChildren().add(circle);

            // Зберігаємо координати
            points.add(new Point(x, y));

            // Вивід координат у консоль
            System.out.println("Клік: x=" + x + ", y=" + y);
        });

        button.setOnAction(e -> {
            drawVoronoyDiagram(new ArrayList<>(points));
            points.clear();
        });

        stage.setScene(scene);
        stage.setTitle("Voronoy");
        stage.show();
    }

    public void drawVoronoyDiagram(List<Point> polygon) {
        polygon.sort((p1, p2) -> p1.getX() != p2.getX() ? Double.compare(p1.getX(), p2.getX()) : Double.compare(p1.getY(), p2.getY()));

        polygon.forEach(p -> {
            System.out.println(p.getX() + " " + p.getY());
        });

        Set<Edge> visitedEdges = new HashSet<>();

        buildVoronoyDiagram(polygon.stream().toList()).values().forEach(cell -> {
            Edge boundary = cell.getBoundary();
            if (boundary == null) return;

            // 1. Обход вперед (по часовой / против часовой стрелке)
            Edge nextEdge = boundary;
            do {
                checkAndDrawEdge(nextEdge, visitedEdges, Color.BLUE);
                nextEdge = nextEdge.getNext();
            } while (nextEdge != null && !Objects.equals(boundary, nextEdge));

            // 2. Обход назад (в противоположную сторону)
            Edge prevEdge = boundary;
            do {
                checkAndDrawEdge(prevEdge, visitedEdges, Color.BLUE);
                prevEdge = prevEdge.getPrev();
            } while (prevEdge != null && !Objects.equals(boundary, prevEdge));
        });
    }

    /**
     * Метод проверяет ребро на уникальность и рисует его ровно один раз.
     */
    private void checkAndDrawEdge(Edge edge, Set<Edge> visitedEdges, Color color) {
        // Если это полуребро (или его близнец) уже обрабатывалось — выходим
        if (visitedEdges.contains(edge)) {
            return;
        }

        Point startPoint = edge.getPoint();
        Edge twinEdge = edge.getTwin();

        if (twinEdge != null && startPoint != null && twinEdge.getPoint() != null) {
            Point endPoint = twinEdge.getPoint();

            javafx.scene.shape.Line line = new javafx.scene.shape.Line(
                    startPoint.getX(), startPoint.getY(),
                    endPoint.getX(), endPoint.getY()
            );
            line.setStroke(color);
            line.setStrokeWidth(0.5);
            pane.getChildren().add(line);
        }

        // Маркируем обе стороны ребра как посещенные, чтобы избежать повторной отрисовки
        visitedEdges.add(edge);
        if (twinEdge != null) {
            visitedEdges.add(twinEdge);
        }
    }

    private Set<Point> buildConvexHull(List<Point> points) {
        if (points.size() <= 2) {
            return new HashSet<>(points);
        }
        Point point = points.stream().min((p1, p2) -> {
            if (p1.getY() != p2.getY()) {
                return Double.compare(p1.getY(), p2.getY());
            }

            return Double.compare(p1.getX(), p2.getX());
        }).orElse(null);

        List<Point> sortedVertices = points.stream().filter(p -> !p.equals(point)).sorted((p1, p2) -> {
            int compared = Double.compare(atan2(p1.getY() - point.getY(), p1.getX() - point.getX()), atan2(p2.getY() - point.getY(), p2.getX() - point.getX()));
            if (compared == 0) {
                return Double.compare(sqrt(pow(p1.getY() - point.getY(), 2) + pow(p1.getX() - point.getX(), 2)), sqrt(pow(p2.getY() - point.getY(), 2) + pow(p2.getX() - point.getX(), 2)));
            }
            return compared;
        }).toList();

        Stack<Point> convexHull = new Stack<>();
        convexHull.push(sortedVertices.get(0));
        convexHull.push(point);


// Ваш основний цикл тепер виглядає так:
        sortedVertices.forEach(currentPoint -> {
            while (convexHull.size() > 2 && isClockwiseOrCollinear(convexHull.get(convexHull.size() - 2), convexHull.peek(), currentPoint)) {
                convexHull.pop();
            }
            convexHull.push(currentPoint);
        });

        return new HashSet<>(convexHull);
    }

    private static boolean isClockwiseOrCollinear(Point startPoint, Point currentPoint, Point nextPoint) {
        return (currentPoint.getX() - startPoint.getX()) * (nextPoint.getY() - currentPoint.getY()) - (currentPoint.getY() - startPoint.getY()) * (nextPoint.getX() - currentPoint.getX()) <= 0;
    }

    private Line getCommonSupport(Set<Point> leftPolygon, Set<Point> rightPolygon, boolean isUpper) {
        Point maxPoint = leftPolygon.stream().max(Comparator.comparingDouble(Point::getX).thenComparing(Point::getY)).orElse(null);
        Point minPoint = rightPolygon.stream().min(Comparator.comparingDouble(Point::getX).thenComparing(Point::getY)).orElse(null);
        Line supportLine = new Line(maxPoint, minPoint);

        Line prevSupportLine;
        do {
            prevSupportLine = new Line(supportLine.getStart(), supportLine.getEnd());
            double prevLength = VectorUtils.getLength(prevSupportLine.getStart(), prevSupportLine.getEnd());
            Point prevDirection = VectorUtils.geDirection(prevSupportLine.getStart(), prevSupportLine.getEnd());

            for (Point leftPoint : leftPolygon) {
                boolean isCollinear = isColLinear(prevDirection, VectorUtils.geDirection(leftPoint, supportLine.getEnd()));
                boolean isShorter = VectorUtils.getLength(leftPoint, supportLine.getEnd()) < prevLength;

                if (is(leftPoint, supportLine, isUpper) || (isCollinear && isShorter)) {
                    supportLine.setStart(leftPoint);
                }
            }

            for (Point rightPoint : rightPolygon) {
                boolean isCollinear = isColLinear(prevDirection, VectorUtils.geDirection(supportLine.getStart(), rightPoint));
                boolean isShorter = VectorUtils.getLength(supportLine.getStart(), rightPoint) < prevLength;

                if (is(rightPoint, supportLine, isUpper) || (isCollinear && isShorter)) {
                    supportLine.setEnd(rightPoint);
                }
            }
        } while (!Objects.equals(supportLine, prevSupportLine));

        return supportLine;
    }

    private boolean isColLinear(Point point, Point other) {
        return point.getNumX() * other.getNumY() == point.getNumY() * other.getNumX();
    }


    private Map<Point, Cell> buildVoronoyDiagram(List<Point> polygon) {
        if (polygon.size() == 1) {
            Map<Point, Cell> diagram = new HashMap<>();
            Point center = polygon.get(0);
            diagram.put(center, new Cell(center, null));
            return diagram;
        } else if (polygon.size() == 2) {
            Map<Point, Cell> diagram = new HashMap<>();
            Point leftCenter = polygon.get(0);
            Point rightCenter = polygon.get(1);

            Line perpendicular = getPerpendicular(new Line(leftCenter, rightCenter));
            Edge leftEdge = new Edge(perpendicular.getStart());
            Edge rightEdge = new Edge(perpendicular.getEnd());

            leftEdge.setTwin(rightEdge);
            rightEdge.setTwin(leftEdge);

            Cell leftCell = new Cell(leftCenter, leftEdge);
            Cell rightCell = new Cell(rightCenter, rightEdge);

            leftEdge.setCell(leftCell);
            rightEdge.setCell(rightCell);

            diagram.put(leftCenter, leftCell);
            diagram.put(rightCenter, rightCell);
            return diagram;
        }

        return joinDiagrams(buildVoronoyDiagram(polygon.subList(0, polygon.size() / 2)), buildVoronoyDiagram(polygon.subList(polygon.size() / 2, polygon.size())));
    }

    private boolean isPointsEqual(Point point, Point other) {
        return (point.getNumX() * other.getDeterminant() == point.getDeterminant() * other.getNumX() && point.getNumY() * other.getDeterminant() == point.getDeterminant() * other.getNumY());
    }

    private Map<Point, Cell> joinDiagrams(Map<Point, Cell> leftDiagram, Map<Point, Cell> rightDiagram) {
        Set<Point> leftPolygon = buildConvexHull(new ArrayList<>(leftDiagram.keySet()));
        Set<Point> rightPolygon = buildConvexHull(new ArrayList<>(rightDiagram.keySet()));

        Line upperCommonSupport = getCommonSupport(leftPolygon, rightPolygon, true);
        Line lowerCommonSupport = getCommonSupport(leftPolygon, rightPolygon, false);

        Point chainPoint = null;
        Edge chainEdge = null;
        Line perpendicular;
        Map<Cell, List<Edge>> excludedEdges = new HashMap<>();
        Map<Cell, Edge> disjunctiveChain = new HashMap<>();


        if (Objects.equals(upperCommonSupport, lowerCommonSupport)) {
            Cell leftCell = leftDiagram.get(upperCommonSupport.getStart());
            Cell rightCell = rightDiagram.get(upperCommonSupport.getEnd());

            perpendicular = getPerpendicular(new Line(leftCell.getCenter(), rightCell.getCenter()));
            Edge leftEdge = new Edge(perpendicular.getStart(), leftCell);
            if (leftCell.getBoundary() == null) {
                leftCell.setBoundary(leftEdge);
            } else {
                idleEdges.put(leftCell, leftEdge);
            }

            Edge rightEdge = new Edge(perpendicular.getEnd(), rightCell);
            if (rightCell.getBoundary() == null) {
                rightCell.setBoundary(rightEdge);
            } else {
                idleEdges.put(rightCell, rightEdge);
            }

            leftEdge.setTwin(rightEdge);
            rightEdge.setTwin(leftEdge);


            Map<Point, Cell> diagram = new HashMap<>();
            diagram.putAll(leftDiagram);
            diagram.putAll(rightDiagram);

            return diagram;
        }

//        if (leftDiagram.size() == 6) {
//            javafx.scene.shape.Line line = new javafx.scene.shape.Line(
//                    lowerCommonSupport.getStart().getX(),  lowerCommonSupport.getStart().getY(),
//                    lowerCommonSupport.getEnd().getX(),  lowerCommonSupport.getEnd().getY()
//            );
//            line.setStroke(Color.BLUE);
//            line.setStrokeWidth(0.5);
//            pane.getChildren().add(line);
//        }


        Edge currentEdge = null;
        while (!Objects.equals(upperCommonSupport, lowerCommonSupport)) {
            if (leftDiagram.size() == 6) {
                if (chainPoint != null) {
                    Circle circle = new Circle(chainPoint.getX(), chainPoint.getY(), 1.5, Color.RED);
                    borderPane.getChildren().add(circle);
                }

                javafx.scene.shape.Line line = new javafx.scene.shape.Line(
                        upperCommonSupport.getStart().getX(), upperCommonSupport.getStart().getY(),
                        upperCommonSupport.getEnd().getX(), upperCommonSupport.getEnd().getY()
                );
                line.setStroke(Color.BLUE);
                line.setStrokeWidth(0.5);
                pane.getChildren().add(line);
            }


            Cell leftCell = leftDiagram.get(upperCommonSupport.getStart());
            Cell rightCell = rightDiagram.get(upperCommonSupport.getEnd());

            perpendicular = getPerpendicular(upperCommonSupport);

            boolean isInfinite = false;
            if (chainPoint == null) {
                isInfinite = true;
                Point point = perpendicular.getStart();
                if (crossProduct(VectorUtils.geDirection(upperCommonSupport.getStart(), upperCommonSupport.getEnd()), VectorUtils.geDirection(upperCommonSupport.getStart(), point)) > 0) {
                    chainPoint = point;
                } else {
                    chainPoint = perpendicular.getEnd();
                }
            }

            double leftDistance = 0;
            Point leftPoint = null;

            List<Edge> leftEdges = new ArrayList<>();
            if (leftCell != null) {
                Optional.ofNullable(leftCell.getBoundary()).ifPresent(leftEdges::add);
                Optional.ofNullable(idleEdges.get(leftCell)).ifPresent(leftEdges::add);
                Optional.ofNullable(excludedEdges.get(leftCell)).ifPresent(leftEdges::addAll);
            }

            Edge leftEdge = getClosestEdge(leftEdges, upperCommonSupport, currentEdge, chainEdge, chainPoint);
            if (leftEdge != null) {
                leftPoint = getPointOfIntersection(upperCommonSupport, leftEdge);
                assert leftPoint != null;
                leftDistance = VectorUtils.getLength(leftPoint, chainPoint);
            }


            double rightDistance = 0;
            Point rightPoint = null;

            List<Edge> rightEdges = new ArrayList<>();
            if (rightCell != null) {
                Optional.ofNullable(rightCell.getBoundary()).ifPresent(rightEdges::add);
                Optional.ofNullable(idleEdges.get(rightCell)).ifPresent(rightEdges::add);
                Optional.ofNullable(excludedEdges.get(rightCell)).ifPresent(rightEdges::addAll);
            }

            Edge rightEdge = getClosestEdge(rightEdges, upperCommonSupport, currentEdge, chainEdge, chainPoint);
            if (rightEdge != null) {
                rightPoint = getPointOfIntersection(upperCommonSupport, rightEdge);
                assert rightPoint != null;
                rightDistance = VectorUtils.getLength(rightPoint, chainPoint);
            }

            if (rightEdge == null && leftEdge == null) {

                throw new RuntimeException();
            } else if (rightEdge != null && leftEdge != null && leftDistance == rightDistance) {
                throw new RuntimeException("distances are equal");
            } else if (leftEdge != null && (rightEdge == null || leftDistance < rightDistance)) {
                Point startPoint = leftEdge.getPoint();
                Point endPoint = leftEdge.getTwin().getPoint();

                if (isPointsEqual(startPoint, leftPoint)) {
                    throw new RuntimeException("edge point");
                } else if (isPointsEqual(endPoint, leftPoint)) {
                    throw new RuntimeException("edge point");
                }


                Edge leftTwinEdge = leftEdge.getTwin();
                Edge nextLeftEdge;
                Edge nextRightEdge;

                assert leftCell != null;
                eraseEdges(leftEdge, excludedEdges, leftPoint, perpendicular);
                nextLeftEdge = new Edge(leftPoint, leftCell);
                nextLeftEdge.setInfinite(false);

                nextRightEdge = new Edge(chainPoint, rightCell);
                nextRightEdge.setInfinite(isInfinite);

                nextRightEdge.setTwin(nextLeftEdge);
                nextLeftEdge.setTwin(nextRightEdge);

                if (leftDiagram.size() == 6) {
                    javafx.scene.shape.Line line = new javafx.scene.shape.Line(
                            nextLeftEdge.getPoint().getX(), nextLeftEdge.getPoint().getY(),
                            nextLeftEdge.getTwin().getPoint().getX(), nextLeftEdge.getTwin().getPoint().getY()
                    );
                    line.setStroke(Color.BLACK);
                    line.setStrokeWidth(0.5);
                    pane.getChildren().add(line);
                }


                Edge edge = disjunctiveChain.get(leftCell);
                if (edge == null) {
                    disjunctiveChain.put(leftCell, nextLeftEdge);
                } else {
                    Edge lastEdge = edge.getLast();
                    if (lastEdge != null && nextLeftEdge.isConnected(lastEdge)) {
                        nextLeftEdge.connect(lastEdge);
                    } else {
                        excludedEdges.computeIfAbsent(leftCell, k -> new ArrayList<>()).add(nextLeftEdge);
                    }
                }

                if (rightCell != null) {
                    edge = disjunctiveChain.get(rightCell);
                    if (edge == null) {
                        Edge boundary = rightCell.getBoundary();
                        if (boundary == null) {
                            rightCell.setBoundary(nextRightEdge);
                        } else {
                            disjunctiveChain.put(rightCell, nextRightEdge);
                        }
                    } else {
                        Edge startEdge = edge.getStart();
                        if (startEdge != null && nextRightEdge.isConnected(startEdge)) {
                            nextRightEdge.connect(startEdge);
                        } else {
                            excludedEdges.computeIfAbsent(rightCell, k -> new ArrayList<>()).add(nextRightEdge);
                        }
                    }
                }

                upperCommonSupport.setStart(leftTwinEdge.getCell().getCenter());
                chainPoint = leftPoint;
                chainEdge = nextLeftEdge;
                currentEdge = leftEdge;
            } else if (leftEdge == null || leftDistance > rightDistance) {
                Point startPoint = rightEdge.getPoint();
                Point endPoint = rightEdge.getTwin().getPoint();

                if (isPointsEqual(startPoint, rightPoint)) {
                    throw new RuntimeException("edge point");
                } else if (isPointsEqual(endPoint, rightPoint)) {
                    throw new RuntimeException("edge point");
                }


                Edge rightTwinEdge = rightEdge.getTwin();
                Edge nextLeftEdge;
                Edge nextRightEdge;

                assert rightCell != null;
                eraseEdges(rightEdge, excludedEdges, rightPoint, perpendicular);
                assert rightTwinEdge != null;
                nextRightEdge = new Edge(chainPoint, rightCell);
                nextRightEdge.setInfinite(isInfinite);

                nextLeftEdge = new Edge(rightPoint, leftCell);
                nextLeftEdge.setInfinite(false);

                nextLeftEdge.setTwin(nextRightEdge);
                nextRightEdge.setTwin(nextLeftEdge);

                if (leftDiagram.size() == 6) {
                    javafx.scene.shape.Line line = new javafx.scene.shape.Line(
                            nextRightEdge.getPoint().getX(), nextRightEdge.getPoint().getY(),
                            nextRightEdge.getTwin().getPoint().getX(), nextRightEdge.getTwin().getPoint().getY()
                    );
                    line.setStroke(Color.BLACK);
                    line.setStrokeWidth(0.5);
                    pane.getChildren().add(line);
                }

                Edge edge = disjunctiveChain.get(rightCell);
                if (edge == null) {
                    disjunctiveChain.put(rightCell, nextRightEdge);
                } else {
                    Edge startEdge = edge.getStart();
                    if (startEdge != null && nextRightEdge.isConnected(startEdge)) {
                        nextRightEdge.connect(startEdge);
                    } else {
                        excludedEdges.computeIfAbsent(rightCell, k -> new ArrayList<>()).add(nextRightEdge);
                    }
                }

                if (leftCell != null) {
                    edge = disjunctiveChain.get(leftCell);
                    if (edge == null) {
                        Edge boundary = leftCell.getBoundary();
                        if (boundary == null) {
                            leftCell.setBoundary(nextLeftEdge);
                        } else {
                            disjunctiveChain.put(leftCell, nextLeftEdge);
                        }
                    } else {
                        Edge lastEdge = edge.getLast();
                        if (lastEdge != null && nextLeftEdge.isConnected(lastEdge)) {
                            nextLeftEdge.connect(lastEdge);
                        } else {
                            excludedEdges.computeIfAbsent(leftCell, k -> new ArrayList<>()).add(nextLeftEdge);
                        }
                    }
                }

                upperCommonSupport.setEnd(rightTwinEdge.getCell().getCenter());
                chainPoint = rightPoint;
                chainEdge = nextRightEdge;
                currentEdge = rightEdge;
            }
        }

        addEdges(disjunctiveChain, excludedEdges);
        perpendicular = getPerpendicular(lowerCommonSupport);

        Edge leftEdge;
        Edge rightEdge;
        Cell leftCell = leftDiagram.get(lowerCommonSupport.getStart());
        Cell rightCell = rightDiagram.get(lowerCommonSupport.getEnd());
        Point leftPoint = perpendicular.getStart();
        assert chainPoint != null;
        if (crossProduct(VectorUtils.geDirection(lowerCommonSupport.getStart(), lowerCommonSupport.getEnd()), VectorUtils.geDirection(lowerCommonSupport.getStart(), leftPoint)) < 0) {
            leftEdge = new Edge(leftPoint, leftCell);
            rightEdge = new Edge(chainPoint, rightCell);
        } else {
            Point rightPoint = perpendicular.getEnd();
            leftEdge = new Edge(rightPoint, leftCell);
            rightEdge = new Edge(chainPoint, rightCell);
        }


        rightEdge.setInfinite(false);
        leftEdge.setInfinite(false);
        leftEdge.setTwin(rightEdge);
        rightEdge.setTwin(leftEdge);

        Edge boundary = leftCell.getBoundary();
        if (boundary != null) {
            Edge startEdge = boundary.getStart();
            Edge lastEdge = boundary.getLast();

            if (isIdle(boundary)) {
                leftEdge.connect(startEdge);
            } else if (lastEdge != null && lastEdge.isConnected(leftEdge)) {
                lastEdge.connect(leftEdge);
            } else if (startEdge != null && startEdge.isConnected(leftEdge)) {
                startEdge.connect(leftEdge);
            }
        }

        boundary = rightCell.getBoundary();
        if (boundary != null) {
            Edge startEdge = boundary.getStart();
            Edge lastEdge = boundary.getLast();

            if (isIdle(boundary)) {
                rightEdge.connect(lastEdge);
            } else if (startEdge != null && startEdge.isConnected(rightEdge)) {
                startEdge.connect(rightEdge);
            } else if (lastEdge != null && lastEdge.isConnected(rightEdge)) {
                lastEdge.connect(rightEdge);
            }
        }

        Map<Point, Cell> diagram = new HashMap<>();
        diagram.putAll(leftDiagram);
        diagram.putAll(rightDiagram);

        return diagram;
    }

    private void addEdges(Map<Cell, Edge> disjunctiveChain, Map<Cell, List<Edge>> excludedEdges) {
        disjunctiveChain.values().forEach(this::addEdge);

        List<Edge> tasks = new ArrayList<>(excludedEdges.values().stream().flatMap(Collection::stream).toList());


        int sizeAtRoundStart = tasks.size();
        int elementsProcessedInRound = 0;

        while (!tasks.isEmpty()) {
            Edge edge = tasks.remove(0); // Беремо перший елемент

            if (isConnected(edge)) {
                addEdge(edge);

                // Є прогрес! Списку стало менше, поточне коло скидається
                sizeAtRoundStart = tasks.size();
                elementsProcessedInRound = 0;
            } else {
                tasks.add(edge);
                elementsProcessedInRound++;
            }

            if (elementsProcessedInRound == sizeAtRoundStart) {
                break;
            }
        }

        List<Edge> edgesToDelete = new ArrayList<>();
        idleEdges.values().forEach(e -> {
            if (isConnected(e)) {
                addEdge(e);
                edgesToDelete.add(e);
            }
        });


        edgesToDelete.forEach(e -> {
            idleEdges.remove(e.getCell());
        });

    }

    private void eraseEdges(Edge edge, Map<Cell, List<Edge>> excludedEdges, Point point, Line line) {
        Cell cell = edge.getCell();
        Edge twinEdge = edge.getTwin();
        Point center = cell.getCenter();

        if (isOnTheSameSide(center, edge.getPoint(), line) && isOnTheSameSide(center, edge.getTwin().getPoint(), line)) {

        } else if (isOnTheSameSide(center, edge.getPoint(), line)) {
            eraseLightEdges(edge, excludedEdges, point, twinEdge, cell);
        } else if (isOnTheSameSide(center, edge.getTwin().getPoint(), line)) {
            eraseLeftEdges(edge, excludedEdges, point, twinEdge, cell);
        }
    }

    private void eraseLightEdges(Edge edge, Map<Cell, List<Edge>> excludedEdges, Point point, Edge twinEdge, Cell cell) {
        Cell rightTwinCell = twinEdge.getCell();
        Point twinPoint = twinEdge.getPoint();

        Edge erasedEdge = EdgeUtils.eraseEdges(excludedEdges, twinEdge, twinPoint);
        if (excludedEdges.get(rightTwinCell) == null && idleEdges.get(rightTwinCell) == null) {
            rightTwinCell.setBoundary(twinEdge);
        }

        twinEdge.setPoint(point);
        twinEdge.setInfinite(false);

        if (erasedEdge != null) {
            excludedEdges.computeIfAbsent(rightTwinCell, k -> new ArrayList<>()).add(erasedEdge);
        }

        EdgeUtils.eraseEdges(excludedEdges, edge, twinPoint);
        if (excludedEdges.get(cell) == null && idleEdges.get(cell) == null) {
            cell.setBoundary(edge);
        }
    }

    private void eraseLeftEdges(Edge edge, Map<Cell, List<Edge>> excludedEdges, Point point, Edge twinEdge, Cell cell) {
        Cell leftTwinCell = twinEdge.getCell();
        Point twinPoint = edge.getPoint();

        Edge erasedEdge = EdgeUtils.eraseEdges(excludedEdges, twinEdge, twinPoint);
        if (excludedEdges.get(leftTwinCell) == null && idleEdges.get(leftTwinCell) == null) {
            leftTwinCell.setBoundary(twinEdge);
        }
        if (erasedEdge != null) {
            excludedEdges.computeIfAbsent(leftTwinCell, k -> new ArrayList<>()).add(erasedEdge);
        }

        EdgeUtils.eraseEdges(excludedEdges, edge, twinPoint);
        if (excludedEdges.get(cell) == null && idleEdges.get(cell) == null) {
            cell.setBoundary(edge);
        }

        edge.setPoint(point);
        edge.setInfinite(false);
    }

    private void addEdge(Edge edge) {
        Edge boundary = edge.getCell().getBoundary();
        Edge firstChainEdge = edge.getStart();
        Edge lastChainEdge = edge.getLast();

        if (firstChainEdge != null && lastChainEdge != null) {
            Point firstPoint;
            Point lastPoint;

            if (firstChainEdge.equals(lastChainEdge)) {
                firstPoint = firstChainEdge.getPoint();
                lastPoint = firstChainEdge.getTwin().getPoint();
            } else {
                firstPoint = getPoint(firstChainEdge);
                lastPoint = getPoint(lastChainEdge);
            }

            Edge firstEdge = null;
            if (firstPoint != null) {
                firstEdge = getConnectedEdge(boundary, firstPoint);
            }

            Edge lastEdge = null;
            if (lastPoint != null) {
                lastEdge = getConnectedEdge(boundary, lastPoint);
            }

            if (firstEdge != null) {
                if (isIdle(firstEdge) && isIdle(firstChainEdge)) {
                    firstChainEdge.connect(firstEdge);
                } else if (firstEdge.getNext() == null && firstEdge.isConnected(firstChainEdge)) {
                    firstEdge.connect(firstChainEdge);
                } else if (firstEdge.getPrev() == null && firstEdge.isConnected(lastChainEdge)) {
                    firstEdge.connect(lastChainEdge);
                }
            }

            if (lastEdge != null) {
                if (isIdle(lastEdge) && isIdle(lastChainEdge)) {
                    lastChainEdge.connect(lastEdge);
                } else if (lastEdge.getPrev() == null && lastEdge.isConnected(lastChainEdge)) {
                    lastEdge.connect(lastChainEdge);
                } else if (lastEdge.getNext() == null && lastEdge.isConnected(firstChainEdge)) {
                    lastEdge.connect(firstChainEdge);

                }
            }
        }
    }

    private Edge getClosestEdge(List<Edge> edges, Line upperCommonSupport, Edge currentEdge, Edge chainEdge, Point chainPoint) {
        if (edges == null || edges.isEmpty()) {
            return null;
        }

        Edge intersectedEdge = null;
        double distance = 0;
        for (Edge edge : edges) {
            Edge nextEdge = edge;
            do {
                if ((chainEdge == null || (!chainEdge.equals(nextEdge) && !chainEdge.getTwin().equals(nextEdge))) && (currentEdge == null || (!currentEdge.equals(nextEdge) && !currentEdge.getTwin().equals(nextEdge)))) {
                    Point intersectPoint = getPointOfIntersection(upperCommonSupport, nextEdge);
                    if (intersectPoint != null && isOutsideCell(currentEdge, chainEdge, intersectPoint) && isIntersected(intersectPoint, nextEdge)) {
                        double currentDistance = VectorUtils.getLength(intersectPoint, chainPoint);
                        if (distance == 0 || currentDistance < distance) {
                            distance = currentDistance;
                            intersectedEdge = nextEdge;
                        }
                    }
                }
                nextEdge = nextEdge.getNext();
            } while (nextEdge != null && !edge.equals(nextEdge));

            Edge prevEdge = edge;
            do {
                if ((chainEdge == null || (!chainEdge.equals(prevEdge) && !chainEdge.getTwin().equals(prevEdge))) && (currentEdge == null || (!currentEdge.equals(prevEdge) && !currentEdge.getTwin().equals(prevEdge)))) {
                    Point intersectPoint = getPointOfIntersection(upperCommonSupport, prevEdge);
                    if (intersectPoint != null && isOutsideCell(currentEdge, chainEdge, intersectPoint) && isIntersected(intersectPoint, prevEdge)) {
                        double currentDistance = VectorUtils.getLength(intersectPoint, chainPoint);
                        if (distance == 0 || currentDistance < distance) {
                            distance = currentDistance;
                            intersectedEdge = prevEdge;
                        }
                    }
                }
                prevEdge = prevEdge.getPrev();
            } while (prevEdge != null && !edge.equals(prevEdge));
        }

        return intersectedEdge;
    }

    public boolean isConnected(Edge edge) {
        Edge boundary = edge.getCell().getBoundary();
        Edge firstChainEdge = edge.getStart();
        Edge lastChainEdge = edge.getLast();

        if (firstChainEdge != null && lastChainEdge != null) {
            Point firstPoint;
            Point lastPoint;

            if (firstChainEdge.equals(lastChainEdge)) {
                firstPoint = firstChainEdge.getPoint();
                lastPoint = firstChainEdge.getTwin().getPoint();
            } else {
                firstPoint = getPoint(firstChainEdge);
                lastPoint = getPoint(lastChainEdge);
            }

            Edge firstEdge = null;
            if (firstPoint != null) {
                firstEdge = getConnectedEdge(boundary, firstPoint);
            }

            Edge lastEdge = null;
            if (lastPoint != null) {
                lastEdge = getConnectedEdge(boundary, lastPoint);
            }

            return firstEdge != null && (firstEdge.isConnected(firstChainEdge) || firstEdge.isConnected(lastChainEdge)) || (lastEdge != null && (lastEdge.isConnected(lastChainEdge) || lastEdge.isConnected(firstChainEdge)));
        }

        return false;
    }


    public static void main(String[] args) {
        launch(args);
    }
}